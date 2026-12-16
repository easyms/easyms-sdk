package com.easyms.it.probe;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Two routes that exist only to observe what the starter derived from a token.
 *
 * <p>The sample's own endpoints are guarded by {@code hasAuthority('admin')}, a CLIENT role, while the
 * imported realm gives its users REALM roles. Asserting on them alone could not distinguish "realm
 * roles are not mapped" from "this user simply lacks the role", so these routes name the authorities
 * and guard on a realm role directly.
 *
 * <p>It lives outside {@code com.easyms.sampleapp} on purpose: under the application's package it would
 * be component-scanned into every test context of this module, and a probe that is always present is a
 * probe that changes what it measures. Tests import it explicitly.
 */
@RestController
@RequestMapping("/it")
public class RealmRoleProbe {

    @GetMapping("/authorities")
    public List<String> authorities(Authentication authentication) {
        return authentication == null ? List.of()
                : authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .sorted()
                .collect(Collectors.toList());
    }

    @GetMapping("/realm-admin")
    @PreAuthorize("hasAuthority('app_admin')")
    public String realmAdminOnly() {
        return "reached";
    }
}
