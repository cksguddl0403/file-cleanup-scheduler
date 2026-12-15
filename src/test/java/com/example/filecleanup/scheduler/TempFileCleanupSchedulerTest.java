package com.example.filecleanup.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TempFileCleanupSchedulerTest {

    /**
     * 삭제 대상 일자(실행일 - 2일) 계산 검증
     * - 일반 일자: 12/15 → 12/13
     * - 월 경계: 12/1 → 11/29, 12/2 → 11/30 (이전 달 말일 포함)
     * - 연 경계: 2027/1/1 → 2026/12/30, 2027/1/2 → 2026/12/31
     * - 윤년: 2028/3/2 → 2028/2/29
     */
    @Test
    void getTargetDate_월_연_경계() {
        assertEquals(LocalDate.of(2026, 12, 13), TempFileCleanupScheduler.getTargetDate(LocalDate.of(2026, 12, 15)));
        assertEquals(LocalDate.of(2026, 11, 29), TempFileCleanupScheduler.getTargetDate(LocalDate.of(2026, 12, 1)));
        assertEquals(LocalDate.of(2026, 11, 30), TempFileCleanupScheduler.getTargetDate(LocalDate.of(2026, 12, 2)));
        assertEquals(LocalDate.of(2026, 12, 30), TempFileCleanupScheduler.getTargetDate(LocalDate.of(2027, 1, 1)));
        assertEquals(LocalDate.of(2026, 12, 31), TempFileCleanupScheduler.getTargetDate(LocalDate.of(2027, 1, 2)));
        assertEquals(LocalDate.of(2028, 2, 29), TempFileCleanupScheduler.getTargetDate(LocalDate.of(2028, 3, 2))); // 윤년
    }

    /**
     * 일자 폴더 재귀 삭제 검증
     * - 일자 폴더(13) 아래 파일(a.zip)과 하위 폴더(sub/b.zip)가 있는 구조를 만든 뒤
     * - deleteWithWalkFileTree 실행 시 하위 파일/폴더뿐 아니라 일자 폴더 자체까지 삭제되는지 확인
     */
    @Test
    void deleteWithWalkFileTree_일자폴더까지_삭제(@TempDir Path tempDir) throws Exception {
        Path dayDir = Files.createDirectory(tempDir.resolve("13"));
        Files.write(dayDir.resolve("a.zip"), "a".getBytes());
        Path sub = Files.createDirectory(dayDir.resolve("sub"));
        Files.write(sub.resolve("b.zip"), "b".getBytes());

        TempFileCleanupScheduler.deleteWithWalkFileTree(dayDir);

        assertFalse(Files.exists(dayDir));
    }
}
