package com.forza.crm.mail;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class MailTokenCipher {
    private final byte[] key;
    private final SecureRandom random=new SecureRandom();
    public MailTokenCipher(@Value("${app.mail.token-encryption-key:}") String encoded) {
        byte[] parsed;
        try { parsed=encoded.isBlank()?new byte[0]:Base64.getDecoder().decode(encoded); } catch(IllegalArgumentException e){parsed=new byte[0];}
        key=parsed.length==32?parsed:new byte[0];
    }
    public boolean configured(){return key.length==32;}
    public String encrypt(String plaintext){
        if(!configured()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mail token encryption is not configured.");
        try { byte[] iv=new byte[12]; random.nextBytes(iv); Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv)); byte[] encrypted=c.doFinal(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8)); return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array()); }
        catch(Exception e){throw new IllegalStateException("Unable to encrypt provider token.",e);}
    }
    public String decrypt(String value){
        if(!configured()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mail token encryption key is not configured.");
        try { byte[] bytes=Base64.getDecoder().decode(value); ByteBuffer b=ByteBuffer.wrap(bytes); byte[] iv=new byte[12]; b.get(iv); byte[] encrypted=new byte[b.remaining()]; b.get(encrypted); Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv)); return new String(c.doFinal(encrypted),java.nio.charset.StandardCharsets.UTF_8); }
        catch(Exception e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Stored mail credentials cannot be decrypted; reconnect the email account.");}
    }
}
