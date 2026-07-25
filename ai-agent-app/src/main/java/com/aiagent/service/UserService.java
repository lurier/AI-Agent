package com.aiagent.service;

import com.aiagent.entity.User;
import com.aiagent.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    
    private final UserRepository userRepository;
    
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    public boolean register(String username, String password, String email) {
        if (userRepository.existsByUsername(username)) {
            return false;
        }
        if (userRepository.existsByEmail(email)) {
            return false;
        }
        User user = new User(username, password, email);
        userRepository.save(user);
        return true;
    }
    
    public boolean login(String username, String password) {
        return userRepository.findByUsername(username)
                .map(user -> user.getPassword().equals(password))
                .orElse(false);
    }
    
    public boolean exists(String username) {
        return userRepository.existsByUsername(username);
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }
}
