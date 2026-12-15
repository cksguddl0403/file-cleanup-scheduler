/**
 * @Class        : TempFileCleanupScheduler.java
 * @description  : 임시 파일 저장 경로의 일자 폴더 삭제 스케줄러 (보관기간 1일)
 */
package com.example.filecleanup.scheduler;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class TempFileCleanupScheduler {

    /** 저장 시 사용하는 일자 폴더 포맷 (일자별 하위 폴더명) */
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("dd");

    /** 삭제 대상 = 실행일 - 2일 (1일 보관 + 1일 갭) */
    private static final long DELETE_GAP_DAYS = 2L;

    private static final ZoneId ZONE_SEOUL = ZoneId.of("Asia/Seoul");

    @Value("${tempfile.dir}")
    private String tempFileDir;

    /**
     *
     * @description 매일 00:10 에 (실행일 - 2일) 에 생성된 파일 삭제
     * @method deleteExpiredFiles
     * @return
     */
    @Scheduled(cron = "0 10 0 * * *", zone = "Asia/Seoul")
    public void deleteExpiredFiles() {
        LocalDate targetDate = getTargetDate(LocalDate.now(ZONE_SEOUL));
        Path targetDir = Paths.get(tempFileDir, targetDate.format(DAY_FORMATTER));

        log.info("[FileCleanScheduler] - Start | targetDate={}, targetDir={}", targetDate, targetDir);

        // 삭제 대상 폴더가 없는 경우
        if (Files.notExists(targetDir)) {
            log.info("[FileCleanScheduler] - Target dir not exists | targetDir={}", targetDir);
            return;
        }

        try {
            deleteWithWalkFileTree(targetDir);
        } catch (IOException e) { // 스케줄러는 다음 실행에 영향이 없도록 예외를 던지지 않음
            log.error("[FileCleanScheduler] - File delete error | targetDir={}", targetDir, e);
            return;
        }

        log.info("[FileCleanScheduler] - End | targetDir={}", targetDir);
    }

    /**
     *
     * @description 실행일 기준 삭제 대상 일자 계산 (월/연 경계는 LocalDate 가 처리)
     * @method getTargetDate
     * @param today 실행일
     * @return 삭제 대상 일자 (today - 2일)
     */
    static LocalDate getTargetDate(LocalDate today) {
        return today.minusDays(DELETE_GAP_DAYS);
    }

    /**
     *
     * @description 일자 폴더(rootDir) 와 하위 파일/폴더 전체 삭제
     * @method deleteWithWalkFileTree
     * @param rootDir 삭제 대상 일자 폴더
     * @return
     */
    static void deleteWithWalkFileTree(final Path rootDir) throws IOException {
        Files.walkFileTree(rootDir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                try {
                    Files.delete(file);
                } catch (IOException e) { // 파일 1건 실패 시 로그만 남기고 나머지 계속 삭제
                    log.error("[FileCleanScheduler] - File delete fail | file={}", file, e);
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                log.error("[FileCleanScheduler] - File access fail | file={}", file, exc);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) throw exc;
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
