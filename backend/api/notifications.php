<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        $stmt = $pdo->prepare("SELECT * FROM notifications WHERE user_id = ? ORDER BY id DESC LIMIT 50");
        $stmt->execute([$user["id"]]);
        sendJson(["success" => true, "notifications" => $stmt->fetchAll()]);
    }
    elseif ($action === "mark_read") {
        $id = (int)($data["id"] ?? 0);
        $stmt = $pdo->prepare("UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?");
        $stmt->execute([$id, $user["id"]]);
        sendJson(["success" => true, "message" => "Notification marked as read"]);
    }
    elseif ($action === "send") {
        requireRole($user, ["admin"]);
        $targetUserId = (int)($data["user_id"] ?? 0);
        $title = trim($data["title"] ?? "");
        $message = trim($data["message"] ?? "");
        $type = trim($data["type"] ?? "info");

        if ($targetUserId <= 0 || $title === "" || $message === "") {
            sendJson(["success" => false, "message" => "Target user, title and message required"], 422);
        }

        $stmt = $pdo->prepare("INSERT INTO notifications (user_id, title, message, type) VALUES (?, ?, ?, ?)");
        $stmt->execute([$targetUserId, $title, $message, $type]);
        sendJson(["success" => true, "message" => "Notification sent"]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
