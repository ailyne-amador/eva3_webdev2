package com.practicas.api.service;

import com.practicas.api.dto.request.LoginRequest;
import com.practicas.api.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
