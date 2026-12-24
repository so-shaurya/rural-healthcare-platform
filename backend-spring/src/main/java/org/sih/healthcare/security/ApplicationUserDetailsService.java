package org.sih.healthcare.security;

import org.sih.healthcare.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ApplicationUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;
    public ApplicationUserDetailsService(UserRepository userRepository) { this.userRepository = userRepository; }
    @Override public UserDetails loadUserByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username).map(AuthenticatedUser::from)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));
    }
}
