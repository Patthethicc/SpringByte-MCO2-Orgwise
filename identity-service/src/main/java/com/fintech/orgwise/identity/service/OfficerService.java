package com.fintech.orgwise.identity.service;

import com.fintech.orgwise.common.dto.PageResponseDTO;
import com.fintech.orgwise.common.exception.BusinessRuleException;
import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.identity.dto.CreateOfficerRequestDTO;
import com.fintech.orgwise.identity.dto.OfficerDTO;
import com.fintech.orgwise.identity.entity.Officer;
import com.fintech.orgwise.identity.entity.Role;
import com.fintech.orgwise.identity.repository.OfficerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Officer directory: admin listing, creation, role changes and activation. The last active
 * admin cannot be removed, and an admin cannot deactivate or demote themselves, so the system
 * always keeps a way back in.
 */
@Service
public class OfficerService {

    private final OfficerRepository officerRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * @param officerRepository officer persistence
     * @param passwordEncoder   BCrypt encoder
     */
    public OfficerService(OfficerRepository officerRepository, PasswordEncoder passwordEncoder) {
        this.officerRepository = officerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * @param id officer ID
     * @return the officer
     * @throws ResourceNotFoundException if no officer has that ID
     */
    @Transactional(readOnly = true)
    public OfficerDTO getById(Long id) {
        return OfficerDTO.from(findById(id));
    }

    /**
     * @param username login name, any case
     * @return the officer
     * @throws ResourceNotFoundException if no officer has that username
     */
    @Transactional(readOnly = true)
    public OfficerDTO getByUsername(String username) {
        return OfficerDTO.from(findByUsername(username));
    }

    /**
     * @param username JWT subject
     * @return the signed-in officer
     * @throws ResourceNotFoundException if the account disappeared
     */
    @Transactional(readOnly = true)
    public OfficerDTO me(String username) {
        return getByUsername(username);
    }

    /**
     * Searches the directory with optional filters.
     *
     * @param search  case-insensitive fragment of username, full name or email; may be null
     * @param role    role filter; may be null
     * @param active  activation filter; may be null
     * @param pageable page request
     * @return a page of matching officers
     */
    @Transactional(readOnly = true)
    public PageResponseDTO<OfficerDTO> list(String search, Role role, Boolean active, Pageable pageable) {
        Specification<Officer> specification = (root, query, cb) -> cb.conjunction();
        if (search != null && !search.isBlank()) {
            String like = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("username")), like),
                    cb.like(cb.lower(root.get("fullName")), like),
                    cb.like(cb.lower(root.get("email")), like)));
        }
        if (role != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("role"), role));
        }
        if (active != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("active"), active));
        }
        Page<Officer> page = officerRepository.findAll(specification, pageable);
        return PageResponseDTO.from(page, OfficerDTO::from);
    }

    /**
     * Admin-only creation with an explicit role.
     *
     * @param request officer data
     * @return the created officer
     * @throws BusinessRuleException if the username or email is already taken
     */
    @Transactional
    public OfficerDTO create(CreateOfficerRequestDTO request) {
        String username = normaliseUsername(request.username());
        String email = normaliseEmail(request.email());
        requireUnique(username, email);
        Officer officer = new Officer(username, passwordEncoder.encode(request.password()),
                request.fullName(), email, request.role());
        return OfficerDTO.from(officerRepository.save(officer));
    }

    /**
     * Changes another officer's role.
     *
     * @param id             officer to change
     * @param role           new role
     * @param actorUsername  admin making the change
     * @return the updated officer
     * @throws BusinessRuleException if the admin would remove their own admin access or the last admin
     */
    @Transactional
    public OfficerDTO changeRole(Long id, Role role, String actorUsername) {
        Officer target = findById(id);
        if (target.getRole() == role) {
            return OfficerDTO.from(target);
        }
        if (target.getUsername().equalsIgnoreCase(actorUsername) && role != Role.ADMIN) {
            throw new BusinessRuleException("You cannot remove your own admin role");
        }
        if (target.getRole() == Role.ADMIN && role != Role.ADMIN && officerRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new BusinessRuleException("At least one active admin must remain");
        }
        target.changeRole(role);
        return OfficerDTO.from(officerRepository.save(target));
    }

    /**
     * Activates or deactivates another officer. Deactivation keeps the row for audit history.
     *
     * @param id            officer to change
     * @param active        desired state
     * @param actorUsername admin making the change
     * @return the updated officer
     * @throws BusinessRuleException if the admin would lock themselves out or remove the last admin
     */
    @Transactional
    public OfficerDTO setActive(Long id, boolean active, String actorUsername) {
        Officer target = findById(id);
        if (target.isActive() == active) {
            return OfficerDTO.from(target);
        }
        if (!active && target.getUsername().equalsIgnoreCase(actorUsername)) {
            throw new BusinessRuleException("You cannot deactivate your own account");
        }
        if (!active && target.getRole() == Role.ADMIN
                && officerRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new BusinessRuleException("At least one active admin must remain");
        }
        if (active) {
            target.activate();
        } else {
            target.deactivate();
        }
        return OfficerDTO.from(officerRepository.save(target));
    }

    private Officer findById(Long id) {
        return officerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Officer " + id + " not found"));
    }

    private Officer findByUsername(String username) {
        return officerRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Officer '" + username + "' not found"));
    }

    private void requireUnique(String username, String email) {
        if (officerRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("Username '" + username + "' is already taken");
        }
        if (officerRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("Email '" + email + "' is already registered");
        }
    }

    private static String normaliseUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static String normaliseEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
