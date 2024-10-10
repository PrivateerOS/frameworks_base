// Copyright 2024, The Android Open Source Project
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

//! This crate provides a [`Reader`] which manages and communicates with an [`ISecureElement`]
//! HAL.  [`Reader`] is not threadsafe, it's the responsibility of [`crate::reader`] to provide
//! the necessary locking to prevent data races.

use std::{
    collections::HashMap,
    mem::swap,
    sync::{Arc, RwLock, Weak},
};

use binder::{
    BinderFeatures,
    ExceptionCode::{ILLEGAL_ARGUMENT, ILLEGAL_STATE, SERVICE_SPECIFIC, UNSUPPORTED_OPERATION},
    Result, Status, Strong,
};
use log::{debug, error, info, trace};

use crate::utils::{binder_exception, service_specific_exception, ServiceSpecificException::*};

use android_hardware_secure_element::aidl::android::hardware::secure_element::ISecureElement as HwSe;
use android_hardware_secure_element::aidl::android::hardware::secure_element::{
    ISecureElement::ISecureElement,
    ISecureElementCallback::{BnSecureElementCallback, ISecureElementCallback},
};

#[derive(Debug, PartialEq, Eq, Hash, Clone, Copy, PartialOrd, Ord)]
pub struct SessionId(pub usize);

#[derive(Debug, PartialEq, Eq, Hash, Clone, Copy, PartialOrd, Ord)]
pub struct ChannelId(pub i8);
pub const BASIC_CHANNEL: ChannelId = ChannelId(0);

#[derive(Debug, Clone, PartialEq)]
pub struct SelectResponse(pub Vec<u8>);

pub type ChannelMap = HashMap<ChannelId, SelectResponse>;
pub type SessionMap = HashMap<SessionId, ChannelMap>;

#[derive(Debug)]
pub struct Reader {
    /// Name of this reader.  It's critical that these names be globally-unique.  In Android, this
    /// is not a problem as long as only one SeReader is created for each SE HAL service.  For unit
    /// tests (which run in parallel) we have to make the names unique for each test thread.
    name: String,

    /// Handle of the underlying SE HAL instance, which is the binder service that communicates
    /// with the actual hardware.
    se_hal: Strong<dyn ISecureElement>,

    /// True if the SE HAL is connected to actual SE hardware.  May be false if the SE is a SIM
    /// which has been removed from the device.
    is_connected: bool,

    /// True if the basic channel was opened without specifying an AID.  Not meaningful if the
    /// basic channel is not yet open.
    is_default_app_selected_on_basic_channel: bool,

    /// Open sessions & channels.
    sessions: SessionMap,

    /// Counter used to create session IDs.
    session_id_counter: usize,
}

impl Reader {
    pub fn new(name: &str, se_hal: Strong<dyn ISecureElement>) -> Result<Reader> {
        Ok(Reader {
            name: name.to_owned(),
            se_hal,
            is_connected: false,
            is_default_app_selected_on_basic_channel: true,
            sessions: SessionMap::new(),
            session_id_counter: 0,
        })
    }

    #[cfg(test)]
    pub fn new_for_test(se_hal: Strong<dyn ISecureElement>, name: &str) -> Result<Reader> {
        Ok(Reader {
            name: name.to_owned(),
            se_hal,
            is_connected: false,
            is_default_app_selected_on_basic_channel: true,
            sessions: SessionMap::new(),
            session_id_counter: 0,
        })
    }

    pub fn init_callback(self_arc: &Arc<RwLock<Reader>>) -> Result<()> {
        let reader = self_arc.read().unwrap();
        reader.se_hal.init(&SeHalCallback::new_native_binder(Arc::downgrade(self_arc)))
    }

    /// Implements [`ISecureElementReader::isSecureElementPresent`].
    pub fn is_secure_element_present(&self) -> Result<bool> {
        let result = self.se_hal.isCardPresent();
        trace!("Queried SE presence: {:?}", result);
        result
    }

    /// Implements [`ISecureElementReader::openSession`].
    pub fn open_session(&mut self) -> Result<SessionId> {
        if !self.is_secure_element_present()? {
            service_specific_exception(SecureElementNotPresent, "Secure Element is not present.")?
        }

        let session_id = SessionId(self.session_id_counter);
        self.sessions.insert(session_id, ChannelMap::new());
        self.session_id_counter += 1;

        trace!("Opened session {}", session_id.0);
        Ok(session_id)
    }

    /// Implements [`ISecureElementReader::closeSessions`].
    pub fn close_sessions(&mut self, send_select: bool) {
        self.close_channels(send_select);
        self.sessions.drain().for_each(|(id, _)| trace!("Closed session {}", id.0));
        assert!(self.sessions.is_empty());
    }

    /// Implements [`ISecureElementReader::reset`].
    pub fn reset(&self) -> Result<bool> {
        // TODO check SECURE_ELEMENT_PRIVILEGED_OPERATION permission.
        if let Err(e) = self.se_hal.reset() {
            error!("Got error {e} resetting SE {}.", self.name);
            // It's odd that we don't propagate the error, but the Java implementation doesn't.
            Ok(false)
        } else {
            Ok(true)
        }
    }

    /// Implements [`ISecureElementSession::getAtr`].
    pub fn get_atr(&self) -> Result<Option<Vec<u8>>> {
        if !self.is_connected {
            return Ok(None);
        }

        let atr = self.se_hal.getAtr()?;
        debug!("ATR: {}", hex::encode(&atr));

        Ok((!atr.is_empty()).then_some(atr))
    }

    /// Implements [`ISecureElementSession::close`].
    pub fn close_session(&mut self, id: SessionId, send_select: bool) {
        trace!("Closing session {}", id.0);
        if let Some(session) = self.sessions.remove(&id) {
            for id in session.into_keys() {
                let _ = self.close_channel_internal(id, send_select);
            }
        } else {
            debug!("Attempted to close closed session {}", id.0);
        }
    }

    /// Implements [`ISecureElementSession::closeChannels`].
    pub fn close_session_channels(&mut self, id: SessionId, send_select: bool) {
        let mut tmp = ChannelMap::new();
        if let Some(channel_map) = self.sessions.get_mut(&id) {
            swap(channel_map, &mut tmp);
        } else {
            error!("Attempted to close channels for closed session {}", id.0);
            return;
        };

        for id in itertools::sorted(tmp.keys()).rev() {
            let _ = self.close_channel_internal(*id, send_select);
        }
    }

    /// Implements [`ISecureElementSession::isClosed`].
    pub fn is_session_closed(&self, session_id: SessionId) -> bool {
        !self.sessions.contains_key(&session_id)
    }

    /// Implements [`ISecureElementSession::openBasicChannel`].
    pub fn open_basic_channel(
        &mut self,
        session_id: SessionId,
        aid: Option<&[u8]>,
        p2: i8,
    ) -> Result<Option<ChannelId>> {
        trace!(
            "Session {}: openBasicChannel() {} P2 = 0x{p2:02x}",
            session_id.0,
            aid.map_or("None".to_string(), hex::encode)
        );

        if !self.is_channel_closed(BASIC_CHANNEL) {
            info!("Sesssion {}: Attempted to re-open basic channel", session_id.0);
            return Ok(None);
        }

        let aid = aid.unwrap_or_default();
        self.validate_channel_open(session_id, p2, aid)?;

        // TODO: set up channel access control

        if self.sessions.values().any(|channel_map| channel_map.contains_key(&BASIC_CHANNEL)) {
            error!("Session {}: Basic channel in use", session_id.0);
            return Ok(None);
        }

        if aid.is_empty() && !self.is_default_app_selected_on_basic_channel {
            error!("Session{} : Default application is not selected", session_id.0);
            return Ok(None);
        }

        let select_response = match self.se_hal.openBasicChannel(aid, p2) {
            Ok(response) => response,
            Err(status) => return convert_hw_exception(status),
        };

        if !aid.is_empty() {
            self.is_default_app_selected_on_basic_channel = false
        };

        self.create_channel(session_id, SelectResponse(select_response), BASIC_CHANNEL)
    }

    /// Implements [`ISecureElementSession::openLogicalChannel`]
    pub fn open_logical_channel(
        &mut self,
        session_id: SessionId,
        aid: Option<&[u8]>,
        p2: i8,
    ) -> Result<Option<ChannelId>> {
        trace!(
            "Session {}: openLogicalChannel() {} P2 = 0x{p2:02x}",
            session_id.0,
            aid.map_or("None".to_string(), hex::encode)
        );

        let aid = aid.unwrap_or_default();
        self.validate_channel_open(session_id, p2, aid)?;

        if self.is_channel_closed(BASIC_CHANNEL) {
            binder_exception(ILLEGAL_STATE, "Can't open logical channel before basic channel")?
        }

        // TODO set up channel access control

        let response = match self.se_hal.openLogicalChannel(aid, p2) {
            Ok(response) => response,
            Err(status) => return convert_hw_exception(status),
        };

        if response.channelNumber <= 0 {
            // Java code returns null, but it seems like this should be an error.
            return Ok(None);
        }

        self.create_channel(
            session_id,
            SelectResponse(response.selectResponse),
            ChannelId(response.channelNumber),
        )
    }

    /// Implements [`ISecureElementChannel::close`]
    pub fn close_channel(&mut self, id: ChannelId, send_select: bool) -> Result<()> {
        for channel_map in self.sessions.values_mut() {
            channel_map.remove(&id);
        }
        self.close_channel_internal(id, send_select)
    }

    /// Implements [`ISecureElementChannel::isClosed`].
    pub fn is_channel_closed(&self, id: ChannelId) -> bool {
        !self.sessions.values().any(|channel_map| channel_map.contains_key(&id))
    }

    /// Implements [`ISecureElementChannel::getSelectResponse`].
    pub fn get_select_response(&self, id: ChannelId) -> Result<Option<Vec<u8>>> {
        for channel_map in self.sessions.values() {
            if let Some(select_response) = channel_map.get(&id) {
                return Ok(Some(select_response.0.clone()));
            }
        }
        Ok(None)
    }

    /// Implements [`ISecureElementChannel::transmit`].
    pub fn transmit(&self, apdu: &[u8]) -> Result<Vec<u8>> {
        self.se_hal.transmit(apdu)
    }

    fn close_channels(&mut self, send_select: bool) {
        let channel_ids_to_close: Vec<ChannelId> =
            self.sessions.values().flat_map(|channel_map| channel_map.keys()).copied().collect();

        for id in channel_ids_to_close.into_iter().rev() {
            let _ = self.close_channel(id, send_select);
        }
    }

    fn close_channel_internal(&mut self, id: ChannelId, send_select: bool) -> Result<()> {
        trace!("Closing channel {}.", id.0);

        if id == BASIC_CHANNEL && send_select {
            info!("Closing basic channel.  Sending SELECT without AID.");
            let _ = self.select(None);
        }

        if !self.is_connected {
            debug!("Can't actually close {}, reader isn't connected.", id.0);
        } else if let Err(e) = self.se_hal.closeChannel(id.0) {
            // Don't report errors closing the basic channel; they're expected.
            if id != BASIC_CHANNEL {
                error!("Error closing channel {}: {e}.", id.0);
            }
        }

        trace!("Closed channel {}", id.0);
        Ok(())
    }

    // select takes &mut self because transmit may close the sessions.
    fn select(&mut self, aid: Option<Vec<u8>>) -> Result<()> {
        let aid = aid.unwrap_or_default();
        let mut select_command = vec![0x00, 0xA4, 0x04, 0x00, aid.len() as u8];
        select_command.extend(aid);

        let response = self.transmit(&select_command)?;
        if response != vec![0x90, 0x00] {
            service_specific_exception(
                NoSuchElement,
                &format!("Incorrect status word {:#?}", response),
            )?
        }
        Ok(())
    }

    fn create_channel(
        &mut self,
        session_id: SessionId,
        select_response: SelectResponse,
        channel_id: ChannelId,
    ) -> Result<Option<ChannelId>> {
        trace!(
            "Session {}: Opened channel {}, SR: {}",
            session_id.0,
            channel_id.0,
            hex::encode(&select_response.0)
        );

        if self.sessions.values().any(|channel_map| channel_map.contains_key(&channel_id)) {
            // The Java implementation didn't check for this happening.  Maybe it's okay?
            error!("Session {}: Re-opened un-closed channel {}?", session_id.0, channel_id.0);
        }

        self.sessions
            .get_mut(&session_id)
            .expect("Session {session_id}: Attempt to create channel in closed session")
            .insert(channel_id, select_response);

        Ok(Some(channel_id))
    }

    fn validate_channel_open(&mut self, session_id: SessionId, p2: i8, aid: &[u8]) -> Result<()> {
        self.check_connected()?;
        self.check_session_open(session_id)?;
        validate_p2(p2)?;
        validate_aid(aid)?;
        Ok(())
    }

    fn check_connected(&mut self) -> Result<()> {
        if !self.is_connected {
            service_specific_exception(
                SecureElementNotConnected,
                "Secure Element is not connected",
            )?;
        };
        Ok(())
    }

    fn check_session_open(&mut self, session_id: SessionId) -> Result<()> {
        if self.is_session_closed(session_id) {
            return binder_exception(ILLEGAL_STATE, "Session is closed");
        }
        Ok(())
    }

    pub fn on_state_change(&mut self, connected: bool, debug_reason: &str) -> Result<()> {
        info!("on_state_change: connected: {connected} reason: {debug_reason}");
        self.is_connected = connected;

        // TODO: Handle access control
        if connected {
            self.is_default_app_selected_on_basic_channel = true;
        } else {
            self.close_channels(/* send_select */ false);
        }

        // TODO send state changed message.

        Ok(())
    }

    #[cfg(test)]
    pub fn get_open_sessions(&self) -> SessionMap {
        self.sessions.clone()
    }
}

fn convert_hw_exception(status: Status) -> Result<Option<ChannelId>> {
    debug!("Got error {status:?} from SE");
    if status.exception_code() == SERVICE_SPECIFIC {
        match status.service_specific_error() {
            HwSe::CHANNEL_NOT_AVAILABLE => {
                // I would think that returning an error would be the right thing to do, but the
                // Java implementation just returns null, so we do that.
                Ok(None)
            }
            HwSe::UNSUPPORTED_OPERATION => binder_exception(
                UNSUPPORTED_OPERATION,
                "Unsupported operation when opening channel",
            ),
            HwSe::IOERROR => service_specific_exception(IoError, "I/O error when opening channel"),
            HwSe::NO_SUCH_ELEMENT_ERROR => {
                service_specific_exception(NoSuchElement, "No such element when opening channel")
            }
            other => {
                error!("Unknown service-specific error {} when opening channel", other);
                Err(status)
            }
        }
    } else {
        error!("Unexpected binder error {:?}", status.exception_code());
        Err(status)
    }
}

fn validate_aid(aid: &[u8]) -> Result<()> {
    match aid.len() {
        0 | 5..=16 => Ok(()),
        _ => binder_exception(ILLEGAL_ARGUMENT, "AID out of range"),
    }
}

fn validate_p2(p2: i8) -> Result<()> {
    match p2 {
        0x00 | 0x04 | 0x08 | 0x0C => Ok(()),
        other => {
            binder_exception(UNSUPPORTED_OPERATION, &format!("p2 not supported 0x{:02x}", other))
        }
    }
}

#[derive(Debug)]
struct SeHalCallback {
    reader: Weak<RwLock<Reader>>,
}

impl SeHalCallback {
    fn new_native_binder(reader: Weak<RwLock<Reader>>) -> Strong<dyn ISecureElementCallback> {
        BnSecureElementCallback::new_binder(SeHalCallback { reader }, BinderFeatures::default())
    }
}

impl binder::Interface for SeHalCallback {}
impl ISecureElementCallback for SeHalCallback {
    fn onStateChange(&self, connected: bool, debug_reason: &str) -> Result<()> {
        self.reader
            .upgrade()
            .map_or(Ok(()), |r| r.write().unwrap().on_state_change(connected, debug_reason))
    }
}
