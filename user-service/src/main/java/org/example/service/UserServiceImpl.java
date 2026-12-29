package org.example.service;

import org.example.dto.UserDto;
import org.example.dto.UserRequest;
import org.example.model.User;
import org.example.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@Transactional
public class UserServiceImpl implements UserService {
    private static final String TOPIC = "user-lifecycle-events";
    private final UserRepository userRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public UserServiceImpl(UserRepository userRepository, KafkaTemplate<String, String> kafkaTemplate,
                           ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findUserById(Long id) {
        return toDto(getUser(id));
    }

    @Override
    public UserDto createUser(UserRequest request) {
        User user = new User();
        apply(user, request);
        UserDto created = toDto(userRepository.save(user));
        kafkaTemplate.send(TOPIC, created.email(), serialize(new UserLifecycleEvent("CREATED", created.email())));
        return created;
    }

    @Override
    public UserDto updateUser(Long id, UserRequest request) {
        User user = getUser(id);
        apply(user, request);
        return toDto(userRepository.save(user));
    }

    @Override
    public void removeUser(Long id) {
        User user = getUser(id);
        userRepository.delete(user);
        kafkaTemplate.send(TOPIC, user.getEmail(), serialize(new UserLifecycleEvent("DELETED", user.getEmail())));
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "User " + id + " not found"));
    }

    private void apply(User user, UserRequest request) {
        user.setName(request.name());
        user.setAge(request.age());
        user.setEmail(request.email());
    }

    private UserDto toDto(User user) {
        return new UserDto(user.getUserId(), user.getName(), user.getAge(), user.getEmail(), user.getCreatedAt());
    }

    private String serialize(UserLifecycleEvent event) {
        return objectMapper.writeValueAsString(event);
    }
}
