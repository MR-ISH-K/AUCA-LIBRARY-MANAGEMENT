package rw.ac.auca.library.service;

import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Finds the logged-in user for the current request. */
@Service
public class CurrentUserService {

    private final UserRepository users;

    public CurrentUserService(UserRepository users) {
        this.users = users;
    }

    public User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new BadCredentialsException("Please log in to continue.");
        }
        return users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new BadCredentialsException("Please log in to continue."));
    }
}
