package com.dev.hobby.inbound.user.rest;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.application.serches.SearchesQueryService;
import com.dev.hobby.application.user.UserService;
import com.dev.hobby.domain.usecase.GetSearchUserCursorUseCase;
import com.dev.hobby.inbound.global.dto.ActionDto;
import com.dev.hobby.inbound.global.dto.ApiResponse;
import com.dev.hobby.inbound.user.rest.dto.UserDto;
import com.dev.hobby.inbound.user.rest.hateoas.UserActionLinkBuilder;
import com.dev.hobby.inbound.global.util.HttpRequestHelper;
import com.dev.hobby.inbound.global.util.ResponseEntityBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static com.dev.hobby.inbound.global.constants.PageDefaults.DEFAULT_SIZE_STR;
import static com.dev.hobby.inbound.global.constants.PageDefaults.MAX_SIZE;
import static com.dev.hobby.inbound.global.constants.PageDefaults.MIN_SIZE;

/**
 * 사용자 관리 REST ful API Controller
 *
 * <p>HATEOAS Level 3 구현 (Links + Affordances with ActionDto)</p>
 * <p><strong>Fail-Fast 검증:</strong> useCase 호출전 검증 수행</p>
 *
 */
@RestController
@RequestMapping("/api/v2/users")
@Tag(name = "User Management api", description = "사용자 관리 API")
@Slf4j
public class UserControllerV2 extends UserController {

    private final UserActionLinkBuilder userActionLinkBuilder;
    private final ResponseEntityBuilder responseBuilder;
    private final HttpRequestHelper httpRequestHelper;

    private final GetSearchUserCursorUseCase getSearchUserCursorUseCase;

    public UserControllerV2(
            HttpRequestHelper httpRequestHelper,
            UserActionLinkBuilder userActionLinkBuilder,
            ResponseEntityBuilder responseBuilder,
            UserService userService,
            SearchesQueryService searchesQueryService,
            GetSearchUserCursorUseCase getSearchUserCursorUseCase) {
        super(httpRequestHelper, userActionLinkBuilder, responseBuilder, userService, searchesQueryService);

        this.userActionLinkBuilder = userActionLinkBuilder;
        this.responseBuilder = responseBuilder;
        this.httpRequestHelper = httpRequestHelper;

        this.getSearchUserCursorUseCase = getSearchUserCursorUseCase;
    }

    /**
     * 커서 검색 수행 (Phase 2/2)
     *
     * <p>저장된 queryId로 실제 검색을 수행합니다.</p>
     * <p>Cursor 없으면 첫 페이지, 있으면 해당 위치부터 조회합니다.</p>
     *
     * @param queryId MongoDB에 저장된 검색 쿼리 ID
     * @param cursor 현재 커서 위치 (null 이면 첫 페이지)
     * @param size 페이지 크기 (1~100)
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 200 OK + GetSearchUsersCursorResponse + 커서 링크 (self, next, collection)
     */
    @Operation(
            summary = "Get Users with Cursor",
            description = """
            커서 검색 수행 (Phase 2/2)
            저장된 queryId로 실제 검색을 수행합니다.
            """
    )
    @GetMapping("/searches/{queryId}")
    public ResponseEntity<ApiResponse<UserDto.GetSearchesUserCursorResponse<UserDto.UserResponse>>> getSearchesUserCursor(
            @PathVariable String queryId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = DEFAULT_SIZE_STR) @Min(MIN_SIZE) @Max(MAX_SIZE) int size,
            HttpServletRequest httpServletRequest) {

        GetSearchUserCursorUseCase.GetSearchesUserCursorCommand command =
                new GetSearchUserCursorUseCase.GetSearchesUserCursorCommand(queryId,
                        cursor,
                        size,
                        httpRequestHelper.getClientIp(httpServletRequest));

        GetSearchUserCursorUseCase.GetSearchesUserCursorResult result =
                getSearchUserCursorUseCase.getSearchesUserCursor(command);

        List<UserDto.UserResponse> userResponses  = result.users().stream()
                .map(user -> {
                    List<ActionDto> itemLinks  = userActionLinkBuilder.buildUserItemLinks(user.userUniqueId());
                    return new UserDto.UserResponse(user.userUniqueId(),
                            user.email(),
                            user.role(),
                            user.createDateTime(),
                            user.editDateTime(),
                            itemLinks);
                })
                .toList();

        UserDto.CursorResponse cursorResponse = new UserDto.CursorResponse(cursor,
                                                                           result.nextCursor(),
                                                                           result.hasNext(),
                                                                           size);

        UserDto.GetSearchesUserCursorResponse<UserDto.UserResponse> response = new UserDto.GetSearchesUserCursorResponse<>(cursorResponse, userResponses);

        List<ActionDto> links = userActionLinkBuilder.buildGetSearchesUsersCursorLinks(queryId,
                cursor,
                result.nextCursor(),
                result.hasNext(),
                size);

        return responseBuilder.ok(response, links);
    }
}
