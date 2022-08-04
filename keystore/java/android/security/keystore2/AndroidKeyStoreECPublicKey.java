/*
 * Copyright (C) 2015 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.security.keystore2;

import android.annotation.NonNull;
import android.security.KeyStoreSecurityLevel;
import android.security.keymaster.KeymasterDefs;
import android.security.keystore.KeyProperties;
import android.system.keystore2.Authorization;
import android.system.keystore2.KeyDescriptor;
import android.system.keystore2.KeyMetadata;

import java.math.BigInteger;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECFieldFp;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;

/**
 * {@link ECPublicKey} backed by keystore.
 *
 * @hide
 */
public class AndroidKeyStoreECPublicKey extends AndroidKeyStorePublicKey implements ECPublicKey {

    private final ECParameterSpec mParams;
    private final ECPoint mW;

    public AndroidKeyStoreECPublicKey(@NonNull KeyDescriptor descriptor,
            @NonNull KeyMetadata metadata,
            @NonNull byte[] x509EncodedForm,
            @NonNull KeyStoreSecurityLevel securityLevel,
            @NonNull ECParameterSpec params, @NonNull ECPoint w) {
        super(descriptor, metadata, x509EncodedForm, KeyProperties.KEY_ALGORITHM_EC, securityLevel);
        mParams = params;
        mW = w;
    }

    public AndroidKeyStoreECPublicKey(@NonNull KeyDescriptor descriptor,
            @NonNull KeyMetadata metadata,
            @NonNull KeyStoreSecurityLevel securityLevel, @NonNull ECPublicKey info) {
        this(descriptor, metadata, info.getEncoded(), securityLevel, info.getParams(), info.getW());
        if (!"X.509".equalsIgnoreCase(info.getFormat())) {
            throw new IllegalArgumentException(
                    "Unsupported key export format: " + info.getFormat());
        }
    }

    /**
     * Returns the ECParameterSpec for a named curve. Only a handful curves that are used in the
     * tests are implemented.
     */
    private static ECParameterSpec getCurveSpecRef(String name) throws NoSuchAlgorithmException {
        if (name.equals("secp224r1")) {
            return getNistP224Params();
        } else if (name.equals("secp256r1")) {
            return getNistP256Params();
        } else if (name.equals("secp384r1")) {
            return getNistP384Params();
        } else if (name.equals("secp521r1")) {
            return getNistP521Params();
        } else {
            throw new NoSuchAlgorithmException("Curve not implemented:" + name);
        }
    }

    private static ECParameterSpec getNistCurveSpec(
            String decimalP, String decimalN, String hexB, String hexGX, String hexGY) {
        final BigInteger p = new BigInteger(decimalP);
        final BigInteger n = new BigInteger(decimalN);
        final BigInteger three = new BigInteger("3");
        final BigInteger a = p.subtract(three);
        final BigInteger b = new BigInteger(hexB, 16);
        final BigInteger gx = new BigInteger(hexGX, 16);
        final BigInteger gy = new BigInteger(hexGY, 16);
        final int h = 1;
        ECFieldFp fp = new ECFieldFp(p);
        java.security.spec.EllipticCurve curveSpec = new java.security.spec.EllipticCurve(fp, a, b);
        ECPoint g = new ECPoint(gx, gy);
        ECParameterSpec ecSpec = new ECParameterSpec(curveSpec, g, n, h);
        return ecSpec;
    }

    private static ECParameterSpec getNistP224Params() {
        return getNistCurveSpec(
                "26959946667150639794667015087019630673557916260026308143510066298881",
                "26959946667150639794667015087019625940457807714424391721682722368061",
                "b4050a850c04b3abf54132565044b0b7d7bfd8ba270b39432355ffb4",
                "b70e0cbd6bb4bf7f321390b94a03c1d356c21122343280d6115c1d21",
                "bd376388b5f723fb4c22dfe6cd4375a05a07476444d5819985007e34");
    }

    private static ECParameterSpec getNistP256Params() {
        return getNistCurveSpec(
                "115792089210356248762697446949407573530086143415290314195533631308867097853951",
                "115792089210356248762697446949407573529996955224135760342422259061068512044369",
                "5ac635d8aa3a93e7b3ebbd55769886bc651d06b0cc53b0f63bce3c3e27d2604b",
                "6b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296",
                "4fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5");
    }

    private static ECParameterSpec getNistP384Params() {
        return getNistCurveSpec(
                "3940200619639447921227904010014361380507973927046544666794829340"
                        + "4245721771496870329047266088258938001861606973112319",
                "3940200619639447921227904010014361380507973927046544666794690527"
                        + "9627659399113263569398956308152294913554433653942643",
                "b3312fa7e23ee7e4988e056be3f82d19181d9c6efe8141120314088f5013875a"
                        + "c656398d8a2ed19d2a85c8edd3ec2aef",
                "aa87ca22be8b05378eb1c71ef320ad746e1d3b628ba79b9859f741e082542a38"
                        + "5502f25dbf55296c3a545e3872760ab7",
                "3617de4a96262c6f5d9e98bf9292dc29f8f41dbd289a147ce9da3113b5f0b8c0"
                        + "0a60b1ce1d7e819d7a431d7c90ea0e5f");
    }

    private static ECParameterSpec getNistP521Params() {
        return getNistCurveSpec(
                "6864797660130609714981900799081393217269435300143305409394463459"
                        + "18554318339765605212255964066145455497729631139148085803712198"
                        + "7999716643812574028291115057151",
                "6864797660130609714981900799081393217269435300143305409394463459"
                        + "18554318339765539424505774633321719753296399637136332111386476"
                        + "8612440380340372808892707005449",
                "051953eb9618e1c9a1f929a21a0b68540eea2da725b99b315f3b8b489918ef10"
                        + "9e156193951ec7e937b1652c0bd3bb1bf073573df883d2c34f1ef451fd46b503f00",
                "c6858e06b70404e9cd9e3ecb662395b4429c648139053fb521f828af606b4d3d"
                        + "baa14b5e77efe75928fe1dc127a2ffa8de3348b3c1856a429bf97e7e31c2e5bd66",
                "11839296a789a3bc0045c8a5fb42c7d1bd998f54449579b446817afbd17273e6"
                        + "62c97ee72995ef42640c550b9013fad0761353c7086a272c24088be94769fd16650");
    }
    private static String getEcCurveFromKeymaster(int ecCurve) {
        switch (ecCurve) {
            case android.hardware.security.keymint.EcCurve.P_224:
                return "secp224r1";
            case android.hardware.security.keymint.EcCurve.P_256:
                return "secp256r1";
            case android.hardware.security.keymint.EcCurve.P_384:
                return "secp384r1";
            case android.hardware.security.keymint.EcCurve.P_521:
                return "secp521r1";
        }
        return "";
    }
    @Override
    public AndroidKeyStorePrivateKey getPrivateKey() {
        ECParameterSpec params = mParams;
        try {
            for (Authorization a : getAuthorizations()) {
                if (a.keyParameter.tag == KeymasterDefs.KM_TAG_EC_CURVE) {
                    /* TODO need some Java API like below to get ECParameterSpec based on curve name
                     * params = org.conscrypt.OpenSSLECGroupContext.getCurveByName("secp224r1")
                     *              .getECParameterSpec();
                     */
                    params = getCurveSpecRef(getEcCurveFromKeymaster(
                            a.keyParameter.value.getEcCurve()));
                    break;
                }
            }
        } catch (Exception e) {
            android.util.Log.e("AndroidKeyStoreECPublicKey",
                    "Error while constructing ECParameterSpec", e);
        }
        return new AndroidKeyStoreECPrivateKey(
                getUserKeyDescriptor(), getKeyIdDescriptor().nspace, getAuthorizations(),
                getSecurityLevel(), params);
    }

    @Override
    public ECParameterSpec getParams() {
        return mParams;
    }

    @Override
    public ECPoint getW() {
        return mW;
    }
}
