package com.tgecommerce.tg_ecommerce.auth.security;

import com.tgecommerce.tg_ecommerce.user.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final User user;
    private final List<String> permissionNames;
    private final List<GrantedAuthority> authorities;

    public CustomUserDetails(User user, List<String> permissionNames) {
        this.user = user;
        this.permissionNames = List.copyOf(permissionNames);

        List<GrantedAuthority> granted = new ArrayList<>();
        granted.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName()));
        for (String permission : permissionNames) {
            granted.add(new SimpleGrantedAuthority(permission));
        }
        this.authorities = Collections.unmodifiableList(granted);
    }

    public User getUser() {
        return user;
    }

    public Long getId() {
        return user.getId();
    }

    public String getRoleName() {
        return user.getRole().getName();
    }

    public List<String> getPermissionNames() {
        return permissionNames;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled();
    }
}
