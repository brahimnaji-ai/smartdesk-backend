package ai.brahim.smartdesk.user.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

@Component
public class TemporaryPasswordGenerator {
    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        byte[] entropy = new byte[24];
        secureRandom.nextBytes(entropy);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(entropy);
    }
}

