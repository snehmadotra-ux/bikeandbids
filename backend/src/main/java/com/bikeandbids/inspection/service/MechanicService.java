package com.bikeandbids.inspection.service;

import com.bikeandbids.auth.model.Role;
import com.bikeandbids.auth.model.User;
import com.bikeandbids.auth.service.AuthService;
import com.bikeandbids.common.exception.ForbiddenAccessException;
import com.bikeandbids.inspection.dto.MechanicProfileRequest;
import com.bikeandbids.inspection.dto.MechanicProfileResponse;
import com.bikeandbids.inspection.model.MechanicProfile;
import com.bikeandbids.inspection.repository.MechanicProfileRepository;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MechanicService {

    private final AuthService authService;
    private final MechanicProfileRepository mechanicRepository;

    public MechanicService(AuthService authService, MechanicProfileRepository mechanicRepository) {
        this.authService = authService;
        this.mechanicRepository = mechanicRepository;
    }

    @Transactional
    public MechanicProfileResponse upsertMyProfile(Authentication auth, MechanicProfileRequest request) {
        User user = authService.resolveOrSyncCurrentUser(auth);
        if (user.getRole() != Role.MECHANIC && user.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException("Only MECHANIC accounts can maintain a mechanic profile");
        }

        MechanicProfile profile = mechanicRepository.findByUserId(user.getId())
                .map(existing -> {
                    existing.updateProfile(
                            request.serviceCity().trim(),
                            request.specialization().trim(),
                            request.available()
                    );
                    return existing;
                })
                .orElseGet(() -> {
                    MechanicProfile created = new MechanicProfile(
                            user,
                            request.serviceCity().trim(),
                            request.specialization().trim()
                    );
                    created.updateProfile(
                            request.serviceCity().trim(),
                            request.specialization().trim(),
                            request.available()
                    );
                    return created;
                });

        return MechanicProfileResponse.from(mechanicRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public MechanicProfileResponse getMyProfile(Authentication auth) {
        User user = authService.resolveOrSyncCurrentUser(auth);
        MechanicProfile profile = mechanicRepository.findByUserId(user.getId())
                .orElseGet(() -> new MechanicProfile(user, user.getCity(), "General Two-Wheeler Inspection"));
        return MechanicProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public List<MechanicProfileResponse> listAvailable(String city) {
        List<MechanicProfile> profiles = (city != null && !city.isBlank())
                ? mechanicRepository.findByAvailableTrueAndServiceCityIgnoreCaseOrderByRatingDesc(city.trim())
                : mechanicRepository.findByAvailableTrueOrderByRatingDesc();
        return profiles.stream().map(MechanicProfileResponse::from).toList();
    }
}
