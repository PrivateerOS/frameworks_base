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

//! This module implements the ISecureElementReader, ISecureElementSession and
//! ISecureElementChannel interfaces for the SecureElementService.  All of these interfaces may be
//! created by multiple clients, so everything here needs to be fully re-entrant.
//!
//! The concurrency architecture is very simple:  The structs that implement the interfaces,
//! [`AidlReader`], [`AidlSession`] and [`AidlChannel`] are threadsafe because they're immutable.
//! Each is just a simple wrapper that contains an [`Arc<RwLock<_>>`] wrapping a [`Reader`] which
//! contains all of the actual data and logic to implement sessions and channels, and communicate
//! with the SE HAL.  [`Reader`] is not threadsafe, but the wrapping [`RwLock`] ensures that only
//! one thread at a time can use it.  [`AidlSession`] and [`AidlChannel`] contain immutable
//! session and channel IDs, respectively, so when they delegate requests to the underlying
//! [`Reader`] they can tell it which session or channel to operate on.
//!
//! There is only one [`RwLock`] per reader, potentially with many [`Arc`]s pointint to it.  Every
//! operation on a reader requires getting either a read or write lock, depending on whether the
//! operation might mutate the reader state.

mod implementation;

#[cfg(test)]
mod tests;

use std::sync::{Arc, RwLock};

use crate::utils::{service_specific_exception, ServiceSpecificException::IoError};

use android_hardware_secure_element::aidl::android::hardware::secure_element::ISecureElement::ISecureElement;
use android_se_omapi::aidl::android::se::omapi::{
    ISecureElementChannel::{BnSecureElementChannel, ISecureElementChannel},
    ISecureElementListener::ISecureElementListener,
    ISecureElementReader::{BnSecureElementReader, ISecureElementReader},
    ISecureElementSession::{BnSecureElementSession, ISecureElementSession},
};

use binder::{
    BinderFeatures, DeathRecipient, ExceptionCode::SERVICE_SPECIFIC, IBinder, Result, Status,
    Strong,
};
use log::{error, trace};

pub struct AidlReader {
    reader: Arc<RwLock<Reader>>,
}

use implementation::{ChannelId, Reader, SessionId};

#[allow(unused_variables)]
impl AidlReader {
    pub fn new_native_binder(
        name: &str,
        se_hal: Strong<dyn ISecureElement>,
    ) -> Result<Strong<dyn ISecureElementReader>> {
        let reader = Arc::new(RwLock::new(Reader::new(name, se_hal)?));
        trace!("Initializing SE {name}");
        Reader::init_callback(&reader)?;
        trace!("SE {name} initialized, callback established");

        Ok(BnSecureElementReader::new_binder(AidlReader { reader }, BinderFeatures::default()))
    }

    #[cfg(test)]
    fn new_native_binder_for_test(
        name: &str,
        se_hal: Strong<dyn ISecureElement>,
    ) -> Result<(AidlReader, Strong<dyn ISecureElementReader>)> {
        let reader = Arc::new(RwLock::new(Reader::new_for_test(se_hal, name)?));
        Reader::init_callback(&reader)?;

        Ok((
            AidlReader { reader: reader.clone() },
            BnSecureElementReader::new_binder(AidlReader { reader }, BinderFeatures::default()),
        ))
    }

    #[cfg(test)]
    fn get_open_sessions(&self) -> implementation::SessionMap {
        self.reader.read().unwrap().get_open_sessions()
    }
}

impl binder::Interface for AidlReader {}

impl ISecureElementReader for AidlReader {
    fn isSecureElementPresent(&self) -> Result<bool> {
        self.reader.read().unwrap().is_secure_element_present()
    }

    fn openSession(&self) -> Result<Strong<dyn ISecureElementSession>> {
        let session_id = self.reader.write().unwrap().open_session()?;
        Ok(AidlSession::new_native_binder(self.reader.clone(), session_id))
    }

    fn closeSessions(&self) -> Result<()> {
        {
            let this = &self;
            this.reader.write().unwrap()
        }
        .close_sessions(/* send_select */ true);
        Ok(())
    }

    fn reset(&self) -> Result<bool> {
        {
            let this = &self;
            this.reader.read().unwrap()
        }
        .reset()
    }
}

#[derive(Debug)]
struct AidlSession {
    reader: Arc<RwLock<Reader>>,
    id: SessionId,
}

impl AidlSession {
    fn new_native_binder(
        reader: Arc<RwLock<Reader>>,
        id: SessionId,
    ) -> Strong<dyn ISecureElementSession> {
        BnSecureElementSession::new_binder(AidlSession { reader, id }, BinderFeatures::default())
    }
}

impl binder::Interface for AidlSession {}
impl ISecureElementSession for AidlSession {
    fn getAtr(&self) -> Result<Option<Vec<u8>>> {
        self.reader.read().unwrap().get_atr()
    }

    fn close(&self) -> Result<()> {
        self.reader.write().unwrap().close_session(self.id, /* send_select */ false);
        Ok(())
    }

    fn closeChannels(&self) -> Result<()> {
        self.reader.write().unwrap().close_session_channels(self.id, /* send_select */ true);
        Ok(())
    }

    fn isClosed(&self) -> Result<bool> {
        Ok(self.reader.read().unwrap().is_session_closed(self.id))
    }

    fn openBasicChannel(
        &self,
        aid: Option<&[u8]>,
        p2: i8,
        listener: &Strong<dyn ISecureElementListener>,
    ) -> Result<Option<Strong<dyn ISecureElementChannel>>> {
        if let Some(channel_id) = {
            let mut reader = self.reader.write().unwrap();
            reader.open_basic_channel(self.id, aid, p2)
            // The write lock is dropped here so it can (possibly) be acquired in close_on_ioerror.
        }
        .map_err(|e| close_on_ioerror(&self.reader, e))?
        {
            set_up_death_listener(self.reader.clone(), channel_id, listener)?;
            return Ok(Some(AidlChannel::new_native_binder(self.reader.clone(), channel_id)));
        }
        Ok(None)
    }

    fn openLogicalChannel(
        &self,
        aid: Option<&[u8]>,
        p2: i8,
        listener: &Strong<dyn ISecureElementListener>,
    ) -> Result<Option<Strong<dyn ISecureElementChannel>>> {
        if let Some(channel_id) = {
            let mut reader = self.reader.write().unwrap();
            reader.open_logical_channel(self.id, aid, p2)
            // The write lock is dropped here so it can (possibly) be acquired in close_on_ioerror.
        }
        .map_err(|err| close_on_ioerror(&self.reader, err))?
        {
            set_up_death_listener(self.reader.clone(), channel_id, listener)?;
            return Ok(Some(AidlChannel::new_native_binder(self.reader.clone(), channel_id)));
        }
        Ok(None)
    }
}

fn set_up_death_listener(
    reader: Arc<RwLock<Reader>>,
    channel_id: ChannelId,
    listener: &Strong<dyn ISecureElementListener>,
) -> Result<()> {
    let mut recipient = DeathRecipient::new(move || {
        let _ = reader.write().unwrap().close_channel(channel_id, true);
    });

    #[allow(clippy::bind_instead_of_map)]
    listener.as_binder().link_to_death(&mut recipient).or_else(|err| {
        // If testing, don't return INVALID_OPERATION, which we expect because the recipient is a
        // local binder object.
        #[cfg(test)]
        if err == binder::StatusCode::INVALID_OPERATION {
            return Ok(());
        }

        Err(err.into())
    })
}

#[derive(Debug)]
struct AidlChannel {
    reader: Arc<RwLock<Reader>>,
    id: ChannelId,
}

impl AidlChannel {
    fn new_native_binder(
        reader: Arc<RwLock<Reader>>,
        id: ChannelId,
    ) -> Strong<dyn ISecureElementChannel> {
        BnSecureElementChannel::new_binder(AidlChannel { reader, id }, BinderFeatures::default())
    }
}

impl binder::Interface for AidlChannel {}
impl ISecureElementChannel for AidlChannel {
    fn close(&self) -> Result<()> {
        self.reader.write().unwrap().close_channel(self.id, /* send_select */ true)
    }

    fn isClosed(&self) -> Result<bool> {
        Ok(self.reader.read().unwrap().is_channel_closed(self.id))
    }

    fn isBasicChannel(&self) -> Result<bool> {
        Ok(self.id == implementation::BASIC_CHANNEL)
    }

    fn getSelectResponse(&self) -> Result<Option<Vec<u8>>> {
        self.reader.read().unwrap().get_select_response(self.id)
    }

    fn transmit(&self, apdu: &[u8]) -> Result<Vec<u8>> {
        // The braces around the `transmit` call avoid a possible deadlock.
        { self.reader.read().unwrap().transmit(apdu) }
            .map_err(|e| close_on_ioerror(&self.reader, e))
    }

    fn selectNext(&self) -> Result<bool> {
        todo!()
    }
}

fn close_on_ioerror(reader: &Arc<RwLock<Reader>>, err: Status) -> Status {
    if err.exception_code() == SERVICE_SPECIFIC && err.service_specific_error() == IoError as i32 {
        error!("Got IOERROR from SE, closing all sessions.");
        reader.write().unwrap().close_sessions(/* send_select */ false);
    }
    err
}
