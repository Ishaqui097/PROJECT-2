package com.forza.crm.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class MailTokenCipherTest {
    private String key() { byte[] value=new byte[32]; for(int i=0;i<value.length;i++)value[i]=(byte)(i+1); return Base64.getEncoder().encodeToString(value); }

    @Test void encryptsRefreshTokensWithAuthenticatedEncryption() {
        MailTokenCipher cipher=new MailTokenCipher(key());
        String encrypted=cipher.encrypt("provider-refresh-token");
        assertThat(encrypted).doesNotContain("provider-refresh-token");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("provider-refresh-token");
        assertThat(cipher.encrypt("provider-refresh-token")).isNotEqualTo(encrypted);
    }

    @Test void refusesMissingOrInvalidEncryptionKeys() {
        MailTokenCipher cipher=new MailTokenCipher("");
        assertThat(cipher.configured()).isFalse();
        assertThatThrownBy(()->cipher.encrypt("secret")).isInstanceOf(ResponseStatusException.class);
    }

    @Test void rejectsTamperedCiphertext() {
        MailTokenCipher cipher=new MailTokenCipher(key());
        String encrypted=cipher.encrypt("provider-refresh-token");
        byte[] bytes=Base64.getDecoder().decode(encrypted); bytes[bytes.length-1]^=1;
        String corrupted=Base64.getEncoder().encodeToString(bytes);
        assertThatThrownBy(()->cipher.decrypt(corrupted)).isInstanceOf(ResponseStatusException.class);
    }
}
