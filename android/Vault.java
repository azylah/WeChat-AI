package io.github.azylah.wechatdraft;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class Vault {
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("local", Context.MODE_PRIVATE);
    }
    private static final String ALIAS = "qinghui.byok";
    private static synchronized SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey)store.getKey(ALIAS, null);
        KeyGenerator gen = KeyGenerator.getInstance("AES", "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }
    static String seal(String input, String provider) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key());
        c.updateAAD(provider.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(c.getIV(),2)+"."+Base64.encodeToString(
                c.doFinal(input.getBytes(StandardCharsets.UTF_8)),2);
    }
    static String open(String boxed, String provider) throws Exception {
        String[] v = boxed.split("\\.");
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(v[0],2)));
        c.updateAAD(provider.getBytes(StandardCharsets.UTF_8));
        return new String(c.doFinal(Base64.decode(v[1],2)), StandardCharsets.UTF_8);
    }
}
