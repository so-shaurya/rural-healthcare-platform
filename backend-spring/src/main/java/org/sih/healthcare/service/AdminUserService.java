package org.sih.healthcare.service;
import java.util.UUID;
import org.sih.healthcare.dto.*;
import org.sih.healthcare.dto.WorkflowDtos.UserAdminResponse;
import org.sih.healthcare.entity.User;
import org.sih.healthcare.entity.Role;
import org.sih.healthcare.exception.ResourceNotFoundException;
import org.sih.healthcare.repository.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service public class AdminUserService { private final UserRepository users; public AdminUserService(UserRepository users){this.users=users;}
 @Transactional(readOnly=true) public PageResponse<UserAdminResponse> list(String search, Pageable p){Page<User> page=search==null||search.isBlank()?users.findAll(p):users.findByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCase(search.trim(),search.trim(),p);return PageResponse.from(page.map(this::dto));}
 @Transactional(readOnly=true) public UserAdminResponse get(UUID id){return dto(users.findById(id).orElseThrow(()->new ResourceNotFoundException("User not found")));}
 @Transactional public UserAdminResponse update(UUID id,UpdateUserRequest request,UUID actorId){if(id.equals(actorId)&&(!request.enabled()||request.role()!=Role.ADMIN))throw new IllegalArgumentException("Administrators cannot disable or remove their own access");User user=users.findById(id).orElseThrow(()->new ResourceNotFoundException("User not found"));user.setRole(request.role());user.setActive(request.enabled());return dto(user);}
 private UserAdminResponse dto(User u){return new UserAdminResponse(u.getId(),u.getDisplayName(),u.getUsername(),u.getRole(),u.isActive(),u.getCreatedAt(),u.getUpdatedAt());}
}
