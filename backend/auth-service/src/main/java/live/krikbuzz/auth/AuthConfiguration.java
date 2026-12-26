package live.krikbuzz.auth;

import com.nimbusds.jose.jwk.RSAKey;
import java.security.KeyPair;
import live.krikbuzz.common.JwtKeys;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class AuthConfiguration {
    @Bean KeyPair signingPair() { return JwtKeys.generate(); }
    @Bean RSAKey signingKey(KeyPair pair) { return JwtKeys.from(pair); }
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean SecurityFilterChain authSecurity(HttpSecurity http) throws Exception { return http.csrf(csrf -> csrf.disable()).authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build(); }
}
