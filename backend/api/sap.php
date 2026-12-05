<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "logs";

try {
    if ($action === "logs") {
        requireRole($user, ["admin"]);
        $stmt = $pdo->query("SELECT * FROM sap_sync_logs ORDER BY id DESC LIMIT 100");
        sendJson(["success" => true, "sync_logs" => $stmt->fetchAll()]);
    }
    elseif ($action === "sync") {
        requireRole($user, ["admin"]);
        $entityType = trim($data["entity_type"] ?? "");
        $entityId = (int)($data["entity_id"] ?? 0);
        $syncAction = trim($data["action_type"] ?? "EXPORT");

        if ($entityType === "" || $entityId <= 0) {
            sendJson(["success" => false, "message" => "Entity type and entity ID required"], 422);
        }

        // Standard SAP Integration preparation (Ready for future SAP enterprise RFC/REST connector)
        $stmt = $pdo->prepare("
            INSERT INTO sap_sync_logs (entity_type, entity_id, action, sync_status, error_message)
            VALUES (?, ?, ?, 'pending', 'Queued for SAP RFC Connector synchronization')
        ");
        $stmt->execute([$entityType, $entityId, $syncAction]);

        sendJson(["success" => true, "message" => "Entity queued in SAP sync buffer", "log_id" => $pdo->lastInsertId()]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
