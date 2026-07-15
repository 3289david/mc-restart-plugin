package com.danwoo.mcrestart.discord;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;

import java.awt.Color;
import java.time.Instant;

/** Central place for every Discord embed the plugin sends, so formatting stays consistent. */
public final class EmbedFactory {

    public static final Color COLOR_INFO = new Color(88, 164, 255);
    public static final Color COLOR_SUCCESS = new Color(87, 242, 135);
    public static final Color COLOR_WARNING = new Color(255, 199, 79);
    public static final Color COLOR_DANGER = new Color(237, 66, 69);

    private EmbedFactory() {
    }

    public static MessageEmbed simple(String title, String description, Color color) {
        return new EmbedBuilder()
                .setTitle(title)
                .setDescription(description)
                .setColor(color)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed serverStart(String version, String tps, int online) {
        return new EmbedBuilder()
                .setTitle("🟢 서버 시작")
                .addField("버전", version, true)
                .addField("TPS", tps, true)
                .addField("플레이어", online + "명", true)
                .setColor(COLOR_SUCCESS)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed serverStop(String reason, String admin) {
        return new EmbedBuilder()
                .setTitle("🔴 서버 종료")
                .addField("사유", reason, false)
                .addField("관리자", admin, true)
                .setColor(COLOR_DANGER)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed crashDetected() {
        return new EmbedBuilder()
                .setTitle("🔴 서버가 비정상 종료되었습니다.")
                .setDescription("이전 실행이 정상적으로 종료되지 않았습니다. 자동 복구를 진행합니다...")
                .setColor(COLOR_DANGER)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed crashRecovered() {
        return new EmbedBuilder()
                .setTitle("🟢 복구 완료")
                .setDescription("서버가 정상적으로 다시 시작되었습니다.")
                .setColor(COLOR_SUCCESS)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed backupComplete(String fileName, long sizeBytes) {
        double mb = sizeBytes / (1024.0 * 1024.0);
        return new EmbedBuilder()
                .setTitle("💾 백업 완료")
                .addField("파일", fileName, false)
                .addField("크기", String.format("%.2f MB", mb), true)
                .setColor(COLOR_SUCCESS)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed restartScheduled(String reason, long seconds) {
        return new EmbedBuilder()
                .setTitle("🔁 재시작 예약됨")
                .addField("사유", reason, false)
                .addField("남은 시간", seconds + "초", true)
                .setColor(COLOR_WARNING)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed restartCancelled() {
        return simple("✅ 재시작 취소됨", "예약된 재시작이 취소되었습니다.", COLOR_INFO);
    }

    public static MessageEmbed monitorAlert(String metric, String value, String threshold) {
        return new EmbedBuilder()
                .setTitle("⚠ 서버 상태 경고")
                .addField("지표", metric, true)
                .addField("현재 값", value, true)
                .addField("기준", threshold, true)
                .setColor(COLOR_WARNING)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed autoOptimize(String action) {
        return simple("🛠 자동 최적화 수행", action, COLOR_INFO);
    }

    public static MessageEmbed adminLog(String action, String executor, String details) {
        return new EmbedBuilder()
                .setTitle("📋 관리자 로그")
                .addField("액션", action, true)
                .addField("실행자", executor, true)
                .addField("상세", details.isBlank() ? "-" : details, false)
                .setColor(COLOR_INFO)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed playerJoin(String name, int online, int max) {
        return simple("➡ " + name + " 접속", "현재 " + online + "/" + max + "명", COLOR_SUCCESS);
    }

    public static MessageEmbed playerLeave(String name, int online, int max) {
        return simple("⬅ " + name + " 퇴장", "현재 " + online + "/" + max + "명", COLOR_WARNING);
    }

    public static MessageEmbed githubRelease(String repo, String tag, String url, String author) {
        return new EmbedBuilder()
                .setTitle("🆕 새 릴리즈: " + tag)
                .setUrl(url)
                .addField("저장소", repo, true)
                .addField("작성자", author, true)
                .setColor(COLOR_SUCCESS)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed githubCommits(String repo, String branch, int count, String summary, String url) {
        return new EmbedBuilder()
                .setTitle("📦 새 커밋 " + count + "개 (" + branch + ")")
                .setUrl(url)
                .addField("저장소", repo, true)
                .setDescription(summary)
                .setColor(COLOR_INFO)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed updateAvailable(String product, String current, String latest, String url) {
        EmbedBuilder builder = new EmbedBuilder()
                .setTitle("⬆ " + product + " 업데이트 발견")
                .addField("현재 버전", current, true)
                .addField("최신 버전", latest, true)
                .setColor(COLOR_WARNING)
                .setTimestamp(Instant.now());
        if (url != null && !url.isBlank()) {
            builder.setUrl(url);
        }
        return builder.build();
    }

    public static MessageEmbed status(String tps, String ram, String cpu, String uptime, int online, int max) {
        return new EmbedBuilder()
                .setTitle("📊 서버 상태")
                .addField("TPS", tps, true)
                .addField("RAM", ram, true)
                .addField("CPU", cpu, true)
                .addField("Uptime", uptime, true)
                .addField("Players", online + "/" + max, true)
                .setColor(COLOR_INFO)
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed maintenance(boolean on) {
        return on
                ? simple("🚧 점검 모드 활성화", "새로운 접속이 차단됩니다.", COLOR_WARNING)
                : simple("✅ 점검 모드 해제", "서버가 정상적으로 열렸습니다.", COLOR_SUCCESS);
    }
}
