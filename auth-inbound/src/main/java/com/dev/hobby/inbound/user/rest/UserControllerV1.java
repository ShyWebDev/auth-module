package com.dev.hobby.inbound.user.rest;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.application.serches.SearchesQueryService;
import com.dev.hobby.application.user.UserService;
import com.dev.hobby.inbound.user.rest.hateoas.UserActionLinkBuilder;
import com.dev.hobby.inbound.global.util.HttpRequestHelper;
import com.dev.hobby.inbound.global.util.ResponseEntityBuilder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 사용자 관리 REST ful API Controller
 *
 * <p>HATEOAS Level 3 구현 (Links + Affordances with ActionDto)</p>
 * <p><strong>Fail-Fast 검증:</strong> useCase 호출전 검증 수행</p>
 *
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User Management api", description = "사용자 관리 API")
@Slf4j
public class UserControllerV1 extends UserController {

    public UserControllerV1(
            HttpRequestHelper httpRequestHelper,
            UserActionLinkBuilder userActionLinkBuilder,
            ResponseEntityBuilder responseBuilder,
            UserService userService,
            SearchesQueryService searchesQueryService) {
        super(httpRequestHelper, userActionLinkBuilder, responseBuilder, userService, searchesQueryService);
    }
}
