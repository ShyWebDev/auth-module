package com.dev.hobby.inbound.auth.rest.hateoas;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.inbound.global.constants.PageDefaults;
import com.dev.hobby.inbound.global.dto.ActionDto;
import com.dev.hobby.inbound.global.util.MessageSourceAccessor;
import com.dev.hobby.inbound.global.util.SchemaExtractor;
import com.dev.hobby.inbound.user.rest.UserControllerV1;
import com.dev.hobby.inbound.user.rest.UserControllerV2;
import com.dev.hobby.inbound.user.rest.dto.UserDto;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthActionLinkBuilder {

    private final MessageSourceAccessor messageAccessor;

    /**
     * HATEOAS rel 값 상수
     */
    private static final class Rel {
        static final String SELF = "self";
        static final String EDIT = "edit";
        static final String COLLECTION = "collection";
        static final String SEARCH = "search";
        static final String RELATED = "related";
        static final String FIRST = "first";
        static final String PREV = "prev";
        static final String NEXT = "next";
        static final String LAST = "last";
    }

    /**
     * 메시지 키 상수
     */
    private static final class MessageKey {
        static final String USER_SELF = "hateoas.user.self";
        static final String USER_UPDATE = "hateoas.user.update";
        static final String USER_CREATE = "hateoas.user.create";
        static final String USER_BATCH = "hateoas.user.batch";
        static final String USERS_COLLECTION = "hateoas.users.collection";
        static final String USERS_COLLECTION_FIRST = "hateoas.users.collection.first";
        static final String USERS_COLLECTION_PREV = "hateoas.users.collection.prev";
        static final String USERS_COLLECTION_NEXT = "hateoas.users.collection.next";
        static final String USERS_COLLECTION_LAST = "hateoas.users.collection.last";
        static final String USERS_SEARCH = "hateoas.users.search";
        static final String USERS_SEARCH_FIRST = "hateoas.users.search.first";
        static final String USERS_SEARCH_NEXT = "hateoas.users.search.next";
    }

    // ==================== URL 생성 헬퍼 메서드 ====================

    /**
     * 개별 사용자 조회 URI 생성
     *
     * @param userUniqueId 사용자 고유 ID
     * @return 사용자 조회 URI
     */
    private String getUserHref(String userUniqueId) {
        return linkTo(methodOn(UserControllerV1.class)
                              .getUser(userUniqueId, null))
                .toUri()
                .toString();
    }

    /**
     * 단일 사용자 생성 URI 생성
     *
     * @return 사용자 생성 URI
     */
    private String getCreateUserHref() {
        return linkTo(methodOn(UserControllerV1.class)
                              .createUser(null, null))
                .toUri()
                .toString();
    }

    /**
     * 배치 사용자 생성 URI 생성
     *
     * @return 배치 생성 URI
     */
    private String getBatchCreateUserHref() {
        return linkTo(methodOn(UserControllerV1.class)
                              .createUserBatch(null, null))
                .toUri()
                .toString();
    }

    /**
     * 오프셋 페이징 검색 URI 생성
     *
     * @return 페이징 검색 URI
     */
    private String getSearchPageHref() {
        return linkTo(methodOn(UserControllerV1.class)
                              .getUsers(PageDefaults.DEFAULT_PAGE, PageDefaults.DEFAULT_SIZE, null, null))
                .toUri()
                .toString();
    }

    /**
     * 커서 검색 쿼리 생성 URI
     *
     * @return 커서 검색 생성 URI
     */
    private String getCreateSearchCursorHref() {
        return linkTo(methodOn(UserControllerV1.class)
                              .createSearchesUserCursor(null, null))
                .toUri()
                .toString();
    }

    // ==================== 공통 액션 생성 헬퍼 ====================

    /**
     * self 액션 생성
     *
     * @param href 리소스 URI
     * @return self 액션
     */
    private ActionDto createSelfAction(String href) {
        return createAction(
                Rel.SELF,
                href,
                MessageKey.USER_SELF,
                HttpMethod.GET,
                null
                           );
    }

    /**
     * edit 액션 생성 (수정 가능 표시)
     *
     * @param href 리소스 URI
     * @return edit 액션
     */
    private ActionDto createEditAction(String href) {
        return createAction(
                Rel.EDIT,
                href,
                MessageKey.USER_UPDATE,
                HttpMethod.PATCH,
                SchemaExtractor.extractRequestSchema(UserDto.UpdateRequest.class)
                           );
    }

    /**
     * collection 액션 생성 (오프셋 페이징 목록)
     *
     * @return collection 액션
     */
    private ActionDto createCollectionAction() {
        return createAction(
                Rel.COLLECTION,
                getSearchPageHref(),
                MessageKey.USERS_COLLECTION,
                HttpMethod.GET,
                null
                           );
    }

    /**
     * search 액션 생성 (커서 검색 시작)
     *
     * @return search 액션
     */
    private ActionDto createSearchAction() {
        return createAction(
                Rel.SEARCH,
                getCreateSearchCursorHref(),
                MessageKey.USERS_SEARCH,
                HttpMethod.POST,
                SchemaExtractor.extractRequestSchema(UserDto.CreateSearchesUserCursorRequest.class)
                           );
    }

    /**
     * related 액션 생성 (단일 사용자 생성)
     *
     * @return 단일 생성 액션
     */
    private ActionDto createRelatedCreateAction() {
        return createAction(
                Rel.RELATED,
                getCreateUserHref(),
                MessageKey.USER_CREATE,
                HttpMethod.POST,
                SchemaExtractor.extractRequestSchema(UserDto.CreateUserRequest.class)
                           );
    }

    /**
     * related 액션 생성 (배치 사용자 생성)
     *
     * @return 배치 생성 액션
     */
    private ActionDto createRelatedBatchCreateAction() {
        return createAction(
                Rel.RELATED,
                getBatchCreateUserHref(),
                MessageKey.USER_BATCH,
                HttpMethod.POST,
                SchemaExtractor.extractRequestSchema(UserDto.BatchCreateRequest.class)
                           );
    }

    // ==================== CRUD 링크 빌더 ====================

    /**
     * CREATE 후 제공할 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>self</b>: 생성된 리소스 조회 (GET)</li>
     *   <li><b>edit</b>: 리소스 수정 (PATCH)</li>
     *   <li><b>collection</b>: 전체 목록 조회 (GET)</li>
     *   <li><b>search</b>: 커서 검색 시작 (POST)</li>
     *   <li><b>related</b>: 추가 배치 생성 (POST)</li>
     * </ul>
     *
     * <h4>Allow Header:</h4>
     * <pre>GET, PATCH, DELETE</pre>
     *
     * @param userUniqueId 생성된 사용자 고유 ID
     * @return 액션 목록
     */
    public List<ActionDto> buildCreateUserLinks(String userUniqueId) {
        String userHref = getUserHref(userUniqueId);

        return List.of(
                createSelfAction(userHref),
                createEditAction(userHref),
                createCollectionAction(),
                createSearchAction(),
                createRelatedBatchCreateAction()
                      );
    }

    /**
     * GET 후 제공할 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>self</b>: 현재 리소스 (GET)</li>
     *   <li><b>edit</b>: 리소스 수정 (PATCH)</li>
     *   <li><b>collection</b>: 전체 목록 (GET)</li>
     *   <li><b>search</b>: 커서 검색 (POST)</li>
     *   <li><b>related</b>: 단일/배치 생성 (POST)</li>
     * </ul>
     *
     * <h4>Allow Header:</h4>
     * <pre>GET, PATCH, DELETE</pre>
     *
     * @param userUniqueId 사용자 고유 ID
     * @return 액션 목록
     */
    public List<ActionDto> buildGetUserLinks(String userUniqueId) {
        String userHref = getUserHref(userUniqueId);

        return List.of(
                createSelfAction(userHref),
                createEditAction(userHref),
                createCollectionAction(),
                createSearchAction(),
                createRelatedCreateAction(),
                createRelatedBatchCreateAction()
                      );
    }

    /**
     * UPDATE 후 제공할 액션 목록
     *
     * <p>GET 과 동일한 액션 제공 (리소스 상태 변경 후 가능한 작업 동일)</p>
     *
     * @param userUniqueId 사용자 고유 ID
     * @return 액션 목록
     * @see #buildGetUserLinks(String)
     */
    public List<ActionDto> buildUpdateUserLinks(String userUniqueId) {
        return buildGetUserLinks(userUniqueId);
    }

    /**
     * DELETE 후 제공할 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>collection</b>: 전체 목록 조회 (GET)</li>
     *   <li><b>search</b>: 커서 검색 시작 (POST)</li>
     *   <li><b>related</b>: 새 사용자 생성 (POST)</li>
     * </ul>
     *
     * <p><b>참고:</b> 리소스가 삭제되었으므로 self, edit 액션은 제공하지 않음</p>
     *
     * @return 액션 목록
     */
    public List<ActionDto> buildDeleteUserLinks() {
        return List.of(
                createCollectionAction(),
                createSearchAction(),
                createRelatedCreateAction(),
                createRelatedBatchCreateAction()
                      );
    }

    /**
     * BATCH CREATE 후 제공할 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>self</b>: 배치 생성 엔드포인트 (POST)</li>
     *   <li><b>collection</b>: 전체 목록 조회 (GET)</li>
     *   <li><b>search</b>: 커서 검색 시작 (POST)</li>
     *   <li><b>related</b>: 단일 생성 (POST)</li>
     * </ul>
     *
     * <h4>Allow Header:</h4>
     * <pre>POST, DELETE</pre>
     *
     * @return 액션 목록
     */
    public List<ActionDto> buildCreateUserBatchLinks() {
        return List.of(
                createAction(
                        Rel.SELF,
                        getBatchCreateUserHref(),
                        MessageKey.USER_BATCH,
                        HttpMethod.POST,
                        SchemaExtractor.extractRequestSchema(UserDto.BatchCreateRequest.class)
                            ),
                createCollectionAction(),
                createSearchAction(),
                createRelatedCreateAction()
                      );
    }

    /**
     * LIST 내 개별 아이템 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>self</b>: 개별 리소스 조회 (GET)</li>
     *   <li><b>edit</b>: 리소스 수정 (PATCH)</li>
     * </ul>
     *
     * <p><b>참고:</b> 목록 응답의 크기를 줄이기 위해 최소한의 액션만 제공</p>
     *
     * <h4>Allow Header:</h4>
     * <pre>GET, PATCH, DELETE</pre>
     *
     * @param userUniqueId 사용자 고유 ID
     * @return 액션 목록
     */
    public List<ActionDto> buildUserItemLinks(String userUniqueId) {
        String userHref = getUserHref(userUniqueId);

        return List.of(
                createSelfAction(userHref),
                createEditAction(userHref)
                      );
    }

    /**
     * PAGE 검색 후 제공할 액션 목록 (오프셋 페이징)
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>self</b>: 현재 페이지 (GET)</li>
     *   <li><b>first</b>: 첫 페이지 (GET)</li>
     *   <li><b>prev</b>: 이전 페이지 (GET, 조건부)</li>
     *   <li><b>next</b>: 다음 페이지 (GET, 조건부)</li>
     *   <li><b>last</b>: 마지막 페이지 (GET)</li>
     *   <li><b>related</b>: 생성 작업 (POST)</li>
     * </ul>
     *
     * <h4>Allow Header:</h4>
     * <pre>GET, DELETE</pre>
     *
     * @param currentPage  현재 페이지 번호 (0-based)
     * @param pageSize     페이지 크기
     * @param totalPages   전체 페이지 수
     * @param searchParams 검색 조건
     * @return 액션 목록
     */
    public List<ActionDto> buildGetUsersLinks(
            int currentPage,
            int pageSize,
            long totalPages,
            UserDto.UserSearchRequest searchParams) {

        List<ActionDto> actions = new ArrayList<>();

        // self (현재 페이지)
        String selfHref = linkTo(methodOn(UserControllerV1.class)
                                         .getUsers(currentPage, pageSize, searchParams, null))
                .toUri()
                .toString();

        actions.add(createAction(
                Rel.SELF,
                selfHref,
                MessageKey.USERS_COLLECTION,
                HttpMethod.GET,
                null
                                ));

        // first (첫 페이지, 항상 제공)
        String firstHref = linkTo(methodOn(UserControllerV1.class)
                                          .getUsers(PageDefaults.DEFAULT_PAGE, pageSize, searchParams, null))
                .toUri()
                .toString();

        actions.add(createAction(
                Rel.FIRST,
                firstHref,
                MessageKey.USERS_COLLECTION_FIRST,
                HttpMethod.GET,
                null
                                ));

        // prev (이전 페이지, 조건부)
        if (currentPage > 0) {
            String prevHref = linkTo(methodOn(UserControllerV1.class)
                                             .getUsers(currentPage - 1, pageSize, searchParams, null))
                    .toUri()
                    .toString();

            actions.add(createAction(
                    Rel.PREV,
                    prevHref,
                    MessageKey.USERS_COLLECTION_PREV,
                    HttpMethod.GET,
                    null
                                    ));
        }

        // next (다음 페이지, 조건부)
        if (currentPage < totalPages - 1) {
            String nextHref = linkTo(methodOn(UserControllerV1.class)
                                             .getUsers(currentPage + 1, pageSize, searchParams, null))
                    .toUri()
                    .toString();

            actions.add(createAction(
                    Rel.NEXT,
                    nextHref,
                    MessageKey.USERS_COLLECTION_NEXT,
                    HttpMethod.GET,
                    null
                                    ));
        }

        // last (마지막 페이지, 항상 제공)
        int lastPageIndex = totalPages > 0 ? (int) totalPages - 1 : 0;
        String lastHref = linkTo(methodOn(UserControllerV1.class)
                                         .getUsers(lastPageIndex, pageSize, searchParams, null))
                .toUri()
                .toString();

        actions.add(createAction(
                Rel.LAST,
                lastHref,
                MessageKey.USERS_COLLECTION_LAST,
                HttpMethod.GET,
                null
                                ));

        // related (생성 작업)
        actions.add(createRelatedCreateAction());
        actions.add(createRelatedBatchCreateAction());

        return actions;
    }

    /**
     * CURSOR 쿼리 생성 후 제공할 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>first</b>: 첫 페이지 조회 (GET)</li>
     *   <li><b>collection</b>: 오프셋 페이징 목록 (GET)</li>
     *   <li><b>related</b>: 생성 작업 (POST)</li>
     * </ul>
     *
     * @param queryId 생성된 커서 쿼리 ID
     * @return 액션 목록
     */
    public List<ActionDto> buildCreateSearchesUserCursorLinks(String queryId) {
        String firstPageHref = linkTo(methodOn(UserControllerV2.class)
                                              .getSearchesUserCursor(queryId, null, PageDefaults.DEFAULT_SIZE, null))
                .toUri()
                .toString();

        return List.of(
                createAction(
                        Rel.FIRST,
                        firstPageHref,
                        MessageKey.USERS_SEARCH_FIRST,
                        HttpMethod.GET,
                        null
                            ),
                createCollectionAction(),
                createRelatedCreateAction(),
                createRelatedBatchCreateAction()
                      );
    }

    /**
     * CURSOR 검색 후 제공할 액션 목록
     *
     * <h4>제공 액션:</h4>
     * <ul>
     *   <li><b>self</b>: 현재 커서 페이지 (GET)</li>
     *   <li><b>next</b>: 다음 커서 페이지 (GET, 조건부)</li>
     *   <li><b>collection</b>: 오프셋 페이징 목록 (GET)</li>
     *   <li><b>related</b>: 생성 작업 (POST)</li>
     * </ul>
     *
     * @param queryId       쿼리 ID
     * @param currentCursor 현재 커서
     * @param nextCursor    다음 커서
     * @param hasNext       다음 페이지 존재 여부
     * @param size          페이지 크기
     * @return 액션 목록
     */
    public List<ActionDto> buildGetSearchesUsersCursorLinks(
            String queryId,
            String currentCursor,
            String nextCursor,
            boolean hasNext,
            int size) {

        List<ActionDto> actions = new ArrayList<>();

        // self (현재 커서 페이지)
        String currentHref = linkTo(methodOn(UserControllerV2.class)
                                            .getSearchesUserCursor(queryId, currentCursor, size, null))
                .toUri()
                .toString();

        actions.add(createAction(
                Rel.SELF,
                currentHref,
                MessageKey.USERS_SEARCH,
                HttpMethod.GET,
                null
                                ));

        // next (다음 커서 페이지, 조건부)
        if (hasNext && !nextCursor.isBlank()) {
            String nextHref = linkTo(methodOn(UserControllerV2.class)
                                             .getSearchesUserCursor(queryId, nextCursor, size, null))
                    .toUri()
                    .toString();

            actions.add(createAction(
                    Rel.NEXT,
                    nextHref,
                    MessageKey.USERS_SEARCH_NEXT,
                    HttpMethod.GET,
                    null
                                    ));
        }

        // collection (오프셋 페이징으로 전환)
        actions.add(createCollectionAction());

        // related (생성 작업)
        actions.add(createRelatedCreateAction());
        actions.add(createRelatedBatchCreateAction());

        return actions;
    }

    // ==================== 공통 액션 생성 메서드 ====================

    /**
     * ActionDto 생성 공통 메서드
     *
     * <p>메시지 키 규칙:</p>
     * <ul>
     *   <li>title: {@code {messageKeyBase}.title}</li>
     *   <li>description: {@code {messageKeyBase}.desc}</li>
     * </ul>
     *
     * @param rel              링크 관계 (self, edit, collection 등)
     * @param href             리소스 URI
     * @param messageKeyBase   메시지 키 기본값 (예: "hateoas.user.self")
     * @param method           HTTP 메서드
     * @param requestSchema    요청 스키마 (nullable)
     * @return 완성된 ActionDto
     */
    private ActionDto createAction(
            String rel,
            String href,
            String messageKeyBase,
            HttpMethod method,
            Map<String, Object> requestSchema) {

        // 현재 로케일 확인 (디버깅용)
        Locale currentLocale = LocaleContextHolder.getLocale();
        log.debug("Current Locale: {}", currentLocale);

        String title = messageAccessor.getMessage(messageKeyBase + ".title");
        String description = messageAccessor.getMessage(messageKeyBase + ".desc");

        log.debug("Title: {}, Description: {}", title, description);

        return ActionDto.builder()
                .rel(rel)
                .href(href)
                .title(messageAccessor.getMessage(messageKeyBase + ".title"))
                .method(method.name())
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .requestSchema(requestSchema)
                .description(messageAccessor.getMessage(messageKeyBase + ".desc"))
                .build();
    }
}
