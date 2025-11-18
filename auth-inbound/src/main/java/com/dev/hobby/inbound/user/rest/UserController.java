package com.dev.hobby.inbound.user.rest;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.application.serches.SearchesQueryService;
import com.dev.hobby.application.user.UserService;
import com.dev.hobby.domain.exception.GlobalRuntimeException;
import com.dev.hobby.domain.usecase.CreateSearchesUserCursorUseCase;
import com.dev.hobby.domain.usecase.CreateUserBatchUseCase;
import com.dev.hobby.domain.usecase.CreateUserUseCase;
import com.dev.hobby.domain.usecase.DeleteUserUseCase;
import com.dev.hobby.domain.usecase.GetUserUseCase;
import com.dev.hobby.domain.usecase.GetUsersUseCase;
import com.dev.hobby.domain.usecase.UpdateUserUseCase;
import com.dev.hobby.inbound.global.dto.ActionDto;
import com.dev.hobby.inbound.global.dto.ApiResponse;
import com.dev.hobby.inbound.user.rest.dto.UserDto;
import com.dev.hobby.inbound.user.rest.hateoas.UserActionLinkBuilder;
import com.dev.hobby.inbound.global.util.HttpRequestHelper;
import com.dev.hobby.inbound.global.util.ResponseEntityBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import static com.dev.hobby.inbound.global.constants.PageDefaults.DEFAULT_PAGE;
import static com.dev.hobby.inbound.global.constants.PageDefaults.DEFAULT_PAGE_STR;
import static com.dev.hobby.inbound.global.constants.PageDefaults.DEFAULT_SIZE_STR;
import static com.dev.hobby.inbound.global.constants.PageDefaults.MAX_SIZE;
import static com.dev.hobby.inbound.global.constants.PageDefaults.MIN_SIZE;


@Slf4j
@RequiredArgsConstructor
public abstract class UserController {

    private final HttpRequestHelper httpRequestHelper;
    private final UserActionLinkBuilder userActionLinkBuilder;
    private final ResponseEntityBuilder responseBuilder;

    private final UserService userService;
    private final SearchesQueryService searchesQueryService;

    /**
     * 단일 사용자 생성 (회원가입)
     *
     * @param request 사용자 생성 요청
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 201 Created + Location 헤더 + UserResponse + HATEOAS 링크
     * @throws GlobalRuntimeException 사용자 생성 실패 시
     */
    @Operation(
            summary = "Create User(Register)",
            description = """
                    사용자 생성(회원가입)
                    이메일과 비밀번호로 새로운 사용자를 생성합니다.
                    RFC 7231 준수
                    """
    )
    @PostMapping
    public ResponseEntity<ApiResponse<UserDto.UserResponse>> createUser(@Valid @RequestBody UserDto.CreateUserRequest request,
                                                                                     HttpServletRequest httpServletRequest) {

        CreateUserUseCase.CreateUserCommand command = new CreateUserUseCase.CreateUserCommand(request.email(),
                        request.password(),
                        httpRequestHelper.getClientIp(httpServletRequest));

        CreateUserUseCase.CreateUserResult result = userService.createUser(command);

        UserDto.UserResponse response = toUserResponse(result);

        List<ActionDto> links = userActionLinkBuilder.buildCreateUserLinks(result.userUniqueId());

        return responseBuilder.createdWithId(response, links, result.userUniqueId());
    }

    /**
     * 사용자 조회
     *
     * @param userUniqueId 사용자 고유 ID
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 200 OK + UserResponse + HATEOAS 링크
     */
    @Operation(
            summary = "Get User",
            description = "사용자 조회"
    )
    @GetMapping("/{userUniqueId}")
    public ResponseEntity<ApiResponse<UserDto.UserResponse>> getUser(@PathVariable String userUniqueId,
                                                                                  HttpServletRequest httpServletRequest) {

        GetUserUseCase.GetUserCommand command = new GetUserUseCase.GetUserCommand(userUniqueId,
                httpRequestHelper.getClientIp(httpServletRequest));

        GetUserUseCase.GetUserResult result = userService.getUser(command);

        UserDto.UserResponse response = toUserResponse(result);

        List<ActionDto> links = userActionLinkBuilder.buildGetUserLinks(userUniqueId);

        return responseBuilder.ok(response, links);
    }

    /**
     * 사용자 수정
     *
     * @param userUniqueId 사용자 고유 ID
     * @param updateRequest 수정 요청 (password, role)
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 200 OK + UserResponse + HATEOAS 링크
     * @throws GlobalRuntimeException 변경사항이 없을 때
     */
    @Operation(
            summary = "Update User",
            description = "사용자 정보 수정"
    )
    @PatchMapping("/{userUniqueId}")
    public ResponseEntity<ApiResponse<UserDto.UserResponse>> updateUser(
            @PathVariable String userUniqueId,
            @RequestBody @Valid UserDto.UpdateRequest updateRequest,
            HttpServletRequest httpServletRequest) {

        if (!updateRequest.hasAnyChange()) {
            throw new GlobalRuntimeException("user.edit.not.change");
        }

        UpdateUserUseCase.UpdateUserCommand command = new UpdateUserUseCase.UpdateUserCommand(userUniqueId,
                                                                                              updateRequest.password(),
                                                                                              updateRequest.role(),
                                                                                              httpRequestHelper.getClientIp(httpServletRequest));

        UpdateUserUseCase.UpdateUserResult result = userService.updateUser(command);

        UserDto.UserResponse response = toUserResponse(result);

        List<ActionDto> links = userActionLinkBuilder.buildUpdateUserLinks(userUniqueId);

        return responseBuilder.ok(response, links);
    }

    /**
     * 사용자 일괄 생성 (일괄 회원가입)
     *
     * <p>여러 사용자를 한 번에 생성합니다.</p>
     * <p>각 사용자는 개별 링크(self, edit)를 포함합니다.</p>
     *
     * @param request 배치 생성 요청 (users: List&lt;CreateUserRequest&gt;)
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 201 Created + List&lt;UserResponse&gt; + HATEOAS 링크 (self, collection, related)
     */
    @Operation(
            summary = "Batch Create User",
            description = """
                    사용자 일괄 생성(일괄회원가입)
                    이메일과 비밀번호로 여러 새로운 사용자를 생성합니다.
                    """
    )
    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<List<UserDto.UserResponse>>> createUserBatch(@Valid @RequestBody UserDto.BatchCreateRequest request,
                                                                                   HttpServletRequest httpServletRequest) {

        String clientIp = httpRequestHelper.getClientIp(httpServletRequest);

        List<CreateUserBatchUseCase.CreateUsersCommand> commands = request.users().stream()
                .map(user -> new CreateUserBatchUseCase.CreateUsersCommand(user.email(),
                        user.password(),
                        clientIp))
                .toList();

        List<CreateUserBatchUseCase.CreateUsersResult> results = userService.createUserBatch(commands);

        List<UserDto.UserResponse> response = results.stream()
                .map(result -> {
                    List<ActionDto> links = userActionLinkBuilder.buildUserItemLinks(result.userUniqueId());
                    return new UserDto.UserResponse(result.userUniqueId(),
                            result.email(),
                            result.role(),
                            result.createDateTime(),
                            result.editDateTime(),
                            links);
                })
                .toList();

        List<ActionDto> links = userActionLinkBuilder.buildCreateUserBatchLinks();


        return responseBuilder.createdAtCurrentUri(response, links);
    }

    /**
     * 사용자 삭제
     *
     * @param userUniqueId 사용자 고유 ID
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 200 OK + null payload + HATEOAS 링크 (collection, related)
     */
    @Operation(
            summary = "Delete User",
            description = "사용자 삭제"
    )
    @DeleteMapping("/{userUniqueId}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable String userUniqueId,
            HttpServletRequest httpServletRequest) {

        DeleteUserUseCase.DeleteUserCommand command = new DeleteUserUseCase.DeleteUserCommand(userUniqueId,
                httpRequestHelper.getClientIp(httpServletRequest));

        userService.deleteUser(command);

        List<ActionDto> links = userActionLinkBuilder.buildDeleteUserLinks();

        return responseBuilder.noContentWithLinks(links);
    }

    /**
     * 사용자 목록 조회 - 전통적 오프셋 페이징
     *
     * <p>페이지 번호(page)와 크기(size)로 조회합니다.</p>
     * <p>first/prev/next/last 네비게이션 링크를 포함합니다.</p>
     *
     * @param page 페이지 번호 (0부터 시작)
     * @param size 페이지 크기 (1~100)
     * @param searchParams 검색 조건 (role, lastLoginDateTime)
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 200 OK + GetSearchUsersPagingResponse + 페이징 네비게이션 링크
     */
    @Operation(
            summary = "Get Users with Offset Paging",
            description = "사용자 목록 조회 - 전통적 오프셋 페이징"
    )
    @GetMapping("")
    public ResponseEntity<ApiResponse<UserDto.GetUsersResponse<UserDto.UserResponse>>> getUsers(
            @RequestParam(defaultValue = DEFAULT_PAGE_STR) @Min(DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = DEFAULT_SIZE_STR) @Min(MIN_SIZE) @Max(MAX_SIZE) int size,
            @Valid @ModelAttribute UserDto.UserSearchRequest searchParams,
            HttpServletRequest httpServletRequest) {

        GetUsersUseCase.GetUsersCommand command =
                new GetUsersUseCase.GetUsersCommand(page,
                        size,
                        searchParams.role(),
                        searchParams.lastLoginDateTime(),
                        httpRequestHelper.getClientIp(httpServletRequest));

        GetUsersUseCase.PageResult<GetUsersUseCase.GetUserResult> result = userService.getSearchUsersPaging(command);

        UserDto.GetUsersResponse<UserDto.UserResponse> userResponses = convertToGetUsersResponse(result);

        List<ActionDto> links = userActionLinkBuilder.buildGetUsersLinks(result.page(),
                result.size(),
                result.totalPages(),
                searchParams);

        return responseBuilder.ok(userResponses, links);
    }

    /**
     * 커서 검색 쿼리 생성 (Phase 1/2)
     *
     * <p>검색 조건을 MongoDB에 저장하고 queryId를 반환합니다.</p>
     *
     * @param request 커서 검색 생성 요청 (userSearchRequest)
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @return 200 OK + CreateSearchUserCursorResponse (queryId, createDateTime, expiresDateTime) + 링크 (first, collection)
     */
    @Operation(
            summary = "Create Search users Query",
            description = """
            커서 검색 쿼리 생성 (Phase 1/2)
            검색 조건을 MongoDB에 저장하고 queryId를 반환합니다.
            TTL 1시간 후 자동 만료됩니다.
            """
    )
    @PostMapping("/searches")
    public ResponseEntity<ApiResponse<UserDto.CreateSearchesUserCursorResponse>> createSearchesUserCursor(
            @RequestBody @Valid UserDto.CreateSearchesUserCursorRequest request,
            HttpServletRequest httpServletRequest) {

        CreateSearchesUserCursorUseCase.CreateSearchesUserCursorCommand command = new CreateSearchesUserCursorUseCase.CreateSearchesUserCursorCommand(
                request.userSearchRequest().role(),
                request.userSearchRequest().lastLoginDateTime(),
                httpRequestHelper.getClientIp(httpServletRequest));

        CreateSearchesUserCursorUseCase.CreateSearchesUserCursorResult result =
                searchesQueryService.createSearchUserCursor(command);

        UserDto.CreateSearchesUserCursorResponse response = new UserDto.CreateSearchesUserCursorResponse(result.queryId(),
                                                                                                         result.createDateTime(),
                                                                                                         result.expiresDateTime());

        List<ActionDto> links = userActionLinkBuilder.buildCreateSearchesUserCursorLinks(result.queryId());

        return responseBuilder.createdWithId(response, links, result.queryId());
    }

    /**
     * CreateUserUseCase.CreateUserResult → UserResponse 변환
     *
     * @param result UseCase 실행 결과
     * @return UserResponse (links 는 null)
     */
    private UserDto.UserResponse toUserResponse(CreateUserUseCase.CreateUserResult result) {
        return new UserDto.UserResponse(result.userUniqueId(),
                result.email(),
                result.role(),
                result.createDateTime(),
                result.editDateTime(),
                null);
    }

    /**
     * GetUserResult → UserResponse 변환
     *
     * @param result UseCase 실행 결과
     * @return UserResponse (links 는 null)
     */
    private UserDto.UserResponse toUserResponse(GetUserUseCase.GetUserResult result) {
        return new UserDto.UserResponse(result.userUniqueId(),
                result.email(),
                result.role(),
                result.createDateTime(),
                result.editDateTime(),
                null);
    }

    /**
     * UpdateUserResult → UserResponse 변환
     *
     * @param result UseCase 실행 결과
     * @return UserResponse (links 는 null)
     */
    private UserDto.UserResponse toUserResponse(UpdateUserUseCase.UpdateUserResult result) {
        return new UserDto.UserResponse(result.userUniqueId(),
                result.email(),
                result.role(),
                result.createDateTime(),
                result.editDateTime(),
                null);
    }

    /**
    * GetSearchUserPagingResult → GetSearchUsersPagingResponse 변환
    *
    * <p>UseCase 결과를 API 응답 형식으로 변환합니다.</p>
    * <p>각 사용자에 개별 링크(self, edit)를 포함합니다.</p>
    *
    * @param result UseCase 실행 결과
    * @return GetSearchUsersPagingResponse (페이지 메타데이터 + 사용자 목록)
    */
    private UserDto.GetUsersResponse<UserDto.UserResponse> convertToGetUsersResponse(
            GetUsersUseCase.PageResult<GetUsersUseCase.GetUserResult> result) {

        // 1. 사용자 목록 변환 (각 아이템에 개별 링크 포함)
        List<UserDto.UserResponse> responses = result.content().stream()
                .map(user -> {
                    List<ActionDto> itemLinks = userActionLinkBuilder.buildUserItemLinks(user.userUniqueId());
                    return new UserDto.UserResponse(user.userUniqueId(),
                            user.email(),
                            user.role(),
                            user.createDateTime(),
                            user.editDateTime(),
                            itemLinks);
                })
                .toList();

        // 2. 페이지 메타데이터 생성
        UserDto.PageResponse pageResponse = new UserDto.PageResponse(result.size(),
                result.page(),
                result.totalElements(),
                result.totalPages());

        // 3. 최종 응답 생성
        return new UserDto.GetUsersResponse<>(pageResponse, responses);
    }
}
