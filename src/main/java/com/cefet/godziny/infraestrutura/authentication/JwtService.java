package com.cefet.godziny.infraestrutura.authentication;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.security.Key;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import com.cefet.godziny.infraestrutura.rest.auth.AuthRestConverter;
import org.springframework.beans.factory.annotation.Value;

@Service
public class JwtService {

  private final Key signInKey;
  private final long jwtExpiration;

  public JwtService(
      @Value("${godziny.jwt.secret}") String secretKey,
      @Value("${godziny.jwt.access-expiration-ms}") long jwtExpiration
  ) {
      byte[] keyBytes = Decoders.BASE64.decode(secretKey);
      this.signInKey = Keys.hmacShaKeyFor(keyBytes);
      this.jwtExpiration = jwtExpiration;
  }

  public String extractUsername(String token) {
    return extractClaim(token, Claims::getSubject);
  }

  public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
    final Claims claims = extractAllClaims(token);
    return claimsResolver.apply(claims);
  }

  public String generateToken(UserDetails userDetails) {
    return generateToken(new HashMap<>(), userDetails);
  }

  public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
    return buildToken(extraClaims, userDetails, jwtExpiration);
  }

  private String buildToken(Map<String, Object> extraClaims, UserDetails userDetails, long expiration) {
    return AuthRestConverter.getToken(extraClaims, userDetails, expiration, getSignInKey());
  }

  public boolean isTokenValid(String token, UserDetails userDetails) {
    final String username = extractUsername(token);
    return username.equals(userDetails.getUsername());
  }

  private Claims extractAllClaims(String token) {
    return AuthRestConverter.getAllClaims(token, getSignInKey());
  }

  private Key getSignInKey() {
    return signInKey;
  }
}