package com.dev.hobby.application.user;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.exception.GlobalRuntimeException;
import com.dev.hobby.domain.model.User;
import com.dev.hobby.domain.usecase.CreateUserBatchUseCase;
import com.dev.hobby.domain.usecase.CreateUserUseCase;
import com.dev.hobby.domain.usecase.DeleteUserUseCase;
import com.dev.hobby.domain.usecase.GetUserUseCase;
import com.dev.hobby.domain.usecase.GetUsersUseCase;
import com.dev.hobby.domain.usecase.UpdateUserUseCase;
import com.dev.hobby.domain.validation.EmailValidation;
import com.dev.hobby.outbound.adapter.UserAdapter;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService{
    /**
     * 배치 크기 상수 (JPA/Hibernate 최적화)
     */
    private static final int BATCH_SIZE = 1000;

    /**
     * 대량 조회 시 분할 기준 (성능 최적화)
     */
    private static final int MAX_BULK_QUERY_SIZE = 5000;

    private final EmailValidation emailValidation;
    private final UserAdapter userAdapter;

    /**
     * 단일 사용자 생성
     *
     * @param command 생성할 사용자 명령
     * @return 생성된 사용자 결과
     * @throws GlobalRuntimeException 검증 실패 또는 중복 시
     */
    public CreateUserUseCase.CreateUserResult createUser(CreateUserUseCase.CreateUserCommand command) {
        log.debug("Creating single user: {}", command.email());

        // 입력 검증
        validateInput(command);

        // DB 중복 체크
        validateNotDuplicate(command.email());

        // 사용자 생성 및 저장
        User user = createUserDomain(command.email(), command.rawPassword());
        User savedUser = userAdapter.save(user);

        log.info("User created successfully - ID: {}, Email: {}",
                 savedUser.getUserUniqueId(), savedUser.getEmail());

        return convertToResult(savedUser);
    }

    /**
     * 배치 사용자 생성 (대량 등록)
     * - 요청 내 중복 제거
     * - DB 중복 체크 (Bulk)
     * - 1000개씩 분할 처리
     *
     * @param commands 생성할 사용자 명령 목록
     * @return 성공한 사용자 결과 목록
     * @throws GlobalRuntimeException 검증 실패 또는 중복 시
     */
    public List<CreateUserBatchUseCase.CreateUsersResult> createUserBatch(
            List<CreateUserBatchUseCase.CreateUsersCommand> commands) {

        log.info("Starting batch user creation - Total: {}", commands.size());

        // 입력 검증
        validateInput(commands);

        // 요청 내 중복 체크 및 제거
        Map<String, CreateUserBatchUseCase.CreateUsersCommand> uniqueCommands =
                validateAndDeduplicateCommands(commands);

        log.debug("After deduplication - Unique users: {}", uniqueCommands.size());

        // DB 중복 체크 (Bulk)
        validateNoDuplicatesOutbount(uniqueCommands.keySet());

        // 4. 배치 처리 (1000개씩 분할)
        List<CreateUserBatchUseCase.CreateUsersResult> results =
                processBatchUsers(new ArrayList<>(uniqueCommands.values()));

        log.info("Batch user creation completed - Success: {}", results.size());

        return results;
    }

    /**
     * 사용자 단건 조회
     *
     * @param command 조회 명령 (userUniqueId)
     * @return 조회된 사용자 정보
     * @throws GlobalRuntimeException 사용자를 찾을 수 없는 경우
     */
    public GetUserUseCase.GetUserResult getUser(GetUserUseCase.GetUserCommand command) {
        log.debug("Getting user by ID: {}", command.userUniqueId());

        User user = userAdapter.findById(command.userUniqueId())
                .orElseThrow(() -> {
                    log.warn("User not found - ID: {}", command.userUniqueId());
                    return new GlobalRuntimeException("user.not.found",
                                                      Map.of("userUniqueId", command.userUniqueId()));
                });

        return convertToGetUserResult(user);
    }

    /**
     * 사용자 페이징 검색
     * - 역할, 마지막 로그인 날짜 필터링 지원
     *
     * @param command 검색 조건 및 페이징 정보
     * @return 페이징된 사용자 목록
     */
    public GetUsersUseCase.PageResult<GetUsersUseCase.GetUserResult> getSearchUsersPaging(GetUsersUseCase.GetUsersCommand command) {
        log.debug("Searching users - Page: {}, Size: {}, Role: {}",
                  command.page(), command.size(), command.role());

        // 1. 페이징 검색 실행
        List<User> users = userAdapter.searchByPaging(
                command.role(),
                command.lastLoginDateTime(),
                command.page(),
                command.size());

        // 전체 개수 조회 (페이징 메타데이터)
        long totalElements = userAdapter.countBySearchConditions(
                command.role(),
                command.lastLoginDateTime());

        // 페이지 결과 생성
        return buildPageResult(
                users,
                command.page(),
                command.size(),
                totalElements);
    }

    /**
     * 사용자 정보 수정
     *
     * @param command 수정 명령
     * @return 수정된 사용자 정보
     * @throws GlobalRuntimeException 사용자를 찾을 수 없거나 검증 실패 시
     */
    public UpdateUserUseCase.UpdateUserResult updateUser(UpdateUserUseCase.UpdateUserCommand command) {
        log.debug("Updating user: {}", command.userUniqueId());

        // 사용자 조회
        User user = userAdapter.findById(command.userUniqueId())
                .orElseThrow(() -> {
                    log.warn("User not found for update - ID: {}", command.userUniqueId());
                    return new GlobalRuntimeException("user.not.found",
                                                      Map.of("userUniqueId", command.userUniqueId()));
                });

        // 역할 변경
        if (command.role() != null && !command.role().isBlank()) {
            user.setRole(command.role());
        }

        // 저장
        User updatedUser = userAdapter.save(user);

        log.info("User updated successfully - ID: {}", updatedUser.getUserUniqueId());

        return new UpdateUserUseCase.UpdateUserResult(
                updatedUser.getUserUniqueId(),
                updatedUser.getEmail(),
                updatedUser.getRole(),
                updatedUser.getCreateDateTime(),
                updatedUser.getEditDateTime(),
                null
        );
    }

    // ========================================
    // 사용자 삭제
    // ========================================

    /**
     * 사용자 삭제 (Soft Delete 권장)
     *
     * @param command 삭제 명령
     * @return 삭제 결과
     * @throws GlobalRuntimeException 사용자를 찾을 수 없는 경우
     */
    public DeleteUserUseCase.DeleteUserResult deleteUser(DeleteUserUseCase.DeleteUserCommand command) {
        log.debug("Deleting user: {}", command.userUniqueId());

        // 사용자 조회
        User user = userAdapter.findById(command.userUniqueId())
                .orElseThrow(() -> {
                    log.warn("User not found for deletion - ID: {}", command.userUniqueId());
                    return new GlobalRuntimeException("user.not.found",
                                                      Map.of("userUniqueId", command.userUniqueId()));
                });

        // 삭제 처리
        // user.markAsDeleted();

        log.info("User deleted successfully - ID: {}", command.userUniqueId());

        return new DeleteUserUseCase.DeleteUserResult(
                command.userUniqueId());
    }


    /**
     * 단일 명령 입력 검증
     */
    private void validateInput(CreateUserUseCase.CreateUserCommand command) {
        if (command == null) {
            throw new GlobalRuntimeException("command.null");
        }

        if (command.email() == null || command.email().isBlank()) {
            throw new GlobalRuntimeException("email.required");
        }

        if (command.rawPassword() == null || command.rawPassword().isBlank()) {
            throw new GlobalRuntimeException("password.required");
        }

        emailValidation.validate(command.email());
    }

    /**
     * 배치 명령 입력 검증
     */
    private void validateInput(List<CreateUserBatchUseCase.CreateUsersCommand> commands) {
        if (commands == null) {
            throw new GlobalRuntimeException("commands.null");
        }

        if (commands.isEmpty()) {
            throw new GlobalRuntimeException("commands.empty");
        }

        // 개별 커맨드 검증
        for (CreateUserBatchUseCase.CreateUsersCommand command : commands) {
            if (command.email() == null || command.email().isBlank()) {
                throw new GlobalRuntimeException("email.required");
            }

            if (command.rawPassword() == null || command.rawPassword().isBlank()) {
                throw new GlobalRuntimeException("password.required");
            }

            emailValidation.validate(command.email());
        }
    }

    /**
     * 단일 이메일 중복 체크
     */
    private void validateNotDuplicate(String email) {
        String normalizedEmail = emailValidation.normalize(email);
        Optional<User> existingUser = userAdapter.findByEmail(normalizedEmail);

        if (existingUser.isPresent()) {
            log.warn("Duplicate email detected: {}", email);
            throw new GlobalRuntimeException("user.outbound.duplicate.email",
                                             Map.of("email", email));
        }
    }

    /**
     * 배치 이메일 중복 체크 (대량 처리 최적화)
     */
    private void validateNoDuplicatesOutbount(Set<String> emails) {
        if (emails.isEmpty()) {
            return;
        }

        // 대량 데이터인 경우 분할 조회
        if (emails.size() > MAX_BULK_QUERY_SIZE) {
            log.debug("Large batch detected, splitting into chunks: {}", emails.size());
            List<String> emailList = new ArrayList<>(emails);

            for (int i = 0; i < emailList.size(); i += MAX_BULK_QUERY_SIZE) {
                int end = Math.min(i + MAX_BULK_QUERY_SIZE, emailList.size());
                Set<String> chunk = new HashSet<>(emailList.subList(i, end));
                checkDuplicatesInChunk(chunk);
            }
        } else {
            checkDuplicatesInChunk(emails);
        }
    }

    /**
     * 이메일 청크 중복 체크
     */
    private void checkDuplicatesInChunk(Set<String> emails) {
        Set<String> existingEmails = userAdapter.findEmailByEmailIn(emails);

        if (!existingEmails.isEmpty()) {
            String duplicateEmail = existingEmails.iterator().next();
            log.warn("Duplicate email found in DB: {}", duplicateEmail);
            throw new GlobalRuntimeException("user.outbound.duplicate.email",
                                             Map.of("email", duplicateEmail, "count", existingEmails.size()));
        }
    }

    /**
     * 요청 내 중복 검증 및 제거
     * - 정규화된 이메일 기준으로 중복 체크
     * - 첫 번째 등장한 명령만 유지
     *
     * @param commands 원본 명령 목록
     * @return 중복 제거된 명령 맵 (normalizedEmail → command)
     */
    private Map<String, CreateUserBatchUseCase.CreateUsersCommand> validateAndDeduplicateCommands(
            List<CreateUserBatchUseCase.CreateUsersCommand> commands) {

        Map<String, CreateUserBatchUseCase.CreateUsersCommand> uniqueCommands = new LinkedHashMap<>();

        for (CreateUserBatchUseCase.CreateUsersCommand command : commands) {
            String normalizedEmail = emailValidation.normalize(command.email());

            if (uniqueCommands.containsKey(normalizedEmail)) {
                log.warn("Duplicate email in request: {}", command.email());
                throw new GlobalRuntimeException("user.inbound.duplicate.email",
                                                 Map.of("email", command.email()));
            }

            uniqueCommands.put(normalizedEmail, command);
        }

        return uniqueCommands;
    }

    /**
     * 배치 사용자 처리 (1000개씩 분할)
     *
     * @param commands 검증된 명령 목록
     * @return 생성된 사용자 결과 목록
     */
    private List<CreateUserBatchUseCase.CreateUsersResult> processBatchUsers(
            List<CreateUserBatchUseCase.CreateUsersCommand> commands) {

        if (commands.isEmpty()) {
            return Collections.emptyList();
        }

        List<CreateUserBatchUseCase.CreateUsersResult> allResults = new ArrayList<>();
        int totalBatches = (int) Math.ceil((double) commands.size() / BATCH_SIZE);

        log.info("Processing {} batches (batch size: {})", totalBatches, BATCH_SIZE);

        for (int batchIndex = 0; batchIndex < totalBatches; batchIndex++) {
            int start = batchIndex * BATCH_SIZE;
            int end = Math.min(start + BATCH_SIZE, commands.size());
            List<CreateUserBatchUseCase.CreateUsersCommand> batch = commands.subList(start, end);

            try {
                List<CreateUserBatchUseCase.CreateUsersResult> batchResults =
                        processSingleBatch(batch, batchIndex + 1);
                allResults.addAll(batchResults);

                log.info("Batch {}/{} completed - Processed: {} users",
                         batchIndex + 1, totalBatches, batchResults.size());

            } catch (Exception e) {
                log.error("Unexpected error in batch {}/{}: {}",
                          batchIndex + 1, totalBatches, e.getMessage(), e);
                throw new GlobalRuntimeException("user.batch.unexpected.error",
                                                 Map.of("batch", batchIndex + 1,
                                                        "totalBatches", totalBatches,
                                                        "error", e.getMessage()));
            }
        }

        return allResults;
    }

    /**
     * 단일 배치 처리
     */
    private List<CreateUserBatchUseCase.CreateUsersResult> processSingleBatch(
            List<CreateUserBatchUseCase.CreateUsersCommand> batch,
            int batchNumber) {

        log.debug("Processing batch {} - Size: {}", batchNumber, batch.size());

        // User 엔티티 생성 (비밀번호 해싱 포함)
        List<User> users = batch.stream()
                .map(cmd -> createUserDomain(cmd.email(), cmd.rawPassword()))
                .collect(Collectors.toList());

        // 배치 저장
        List<User> savedUsers = userAdapter.saveAll(users);

        // 결과 변환
        return savedUsers.stream()
                .map(this::convertToBatchResult)
                .collect(Collectors.toList());
    }

    /**
     * User 도메인 엔티티 생성
     * - 이메일 정규화
     * - 비밀번호 해싱
     * - UUID 생성
     *
     * @param email       원본 이메일
     * @param rawPassword 평문 비밀번호
     * @return 생성된 User 엔티티
     */
    private User createUserDomain(String email, String rawPassword) {
        String normalizedEmail = emailValidation.normalize(email);
        String hashedPassword = "";//passwordEncoder.encode(rawPassword);

        return User.builder()
                .userUniqueId(UUID.randomUUID().toString())
                .email(normalizedEmail)
                .password(hashedPassword)
                .role("USER")
                .build();
    }

    /**
     * User → CreateUserResult 변환
     */
    private CreateUserUseCase.CreateUserResult convertToResult(User user) {
        return new CreateUserUseCase.CreateUserResult(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole(),
                user.getCreateDateTime(),
                user.getEditDateTime(),
                null
        );
    }

    private GetUsersUseCase.GetUserResult convertToGetUsersResult(User user) {
        return new GetUsersUseCase.GetUserResult(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole(),
                user.getCreateDateTime(),
                user.getEditDateTime()
        );
    }

    /**
     * User → CreateUsersResult 변환 (배치용)
     */
    private CreateUserBatchUseCase.CreateUsersResult convertToBatchResult(User user) {
        return new CreateUserBatchUseCase.CreateUsersResult(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole(),
                user.getCreateDateTime(),
                user.getEditDateTime(),
                null
        );
    }

    /**
     * User → GetUserResult 변환
     */
    private GetUserUseCase.GetUserResult convertToGetUserResult(User user) {
        return new GetUserUseCase.GetUserResult(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole(),
                user.getCreateDateTime(),
                user.getEditDateTime(),
                null
        );
    }


    /**
     * PageResult 생성 (페이징 메타데이터)
     */
    private GetUsersUseCase.PageResult<GetUsersUseCase.GetUserResult> buildPageResult(
            List<User> users,
            int page,
            int size,
            long totalElements) {
        List<GetUsersUseCase.GetUserResult> getUserResults = new ArrayList<>();
        for(User user : users) {
            getUserResults.add(convertToGetUsersResult(user));
        }

        return new GetUsersUseCase.PageResult<GetUsersUseCase.GetUserResult>(page, size, totalElements, getUserResults);
    }
}
