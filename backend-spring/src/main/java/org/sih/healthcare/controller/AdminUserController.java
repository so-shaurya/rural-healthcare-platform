package org.sih.healthcare.controller;
import jakarta.validation.Valid;
import java.util.UUID;
import org.sih.healthcare.dto.*;
import org.sih.healthcare.dto.WorkflowDtos.UserAdminResponse;
import org.sih.healthcare.security.AuthenticatedUser;
import org.sih.healthcare.service.AdminUserService;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/users") public class AdminUserController { private final AdminUserService service; public AdminUserController(AdminUserService service){this.service=service;}
 @GetMapping public PageResponse<UserAdminResponse> list(@RequestParam(required=false) String search,@PageableDefault(size=20,sort="createdAt",direction=Sort.Direction.DESC) Pageable pageable){return service.list(search,pageable);}
 @GetMapping("/{id}") public UserAdminResponse get(@PathVariable UUID id){return service.get(id);}
 @PatchMapping("/{id}") public UserAdminResponse update(@PathVariable UUID id,@Valid @RequestBody UpdateUserRequest request,Authentication auth){return service.update(id,request,((AuthenticatedUser)auth.getPrincipal()).id());}
}
