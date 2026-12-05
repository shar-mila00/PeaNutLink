<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        if ($user["role"] === "farmer") {
            $stmt = $pdo->prepare("
                SELECT f.*, u.full_name as farmer_name
                FROM fields f
                JOIN users u ON f.farmer_id = u.id
                WHERE f.farmer_id = ?
                ORDER BY f.id DESC
            ");
            $stmt->execute([$user["id"]]);
        } else {
            $stmt = $pdo->query("
                SELECT f.*, u.full_name as farmer_name
                FROM fields f
                JOIN users u ON f.farmer_id = u.id
                ORDER BY f.id DESC
            ");
        }
        sendJson(["success" => true, "fields" => $stmt->fetchAll()]);
    }
    elseif ($action === "get") {
        $id = (int)($_GET["id"] ?? $data["id"] ?? 0);
        $stmt = $pdo->prepare("
            SELECT f.*, u.full_name as farmer_name
            FROM fields f
            JOIN users u ON f.farmer_id = u.id
            WHERE f.id = ?
            LIMIT 1
        ");
        $stmt->execute([$id]);
        $field = $stmt->fetch();

        if (!$field) {
            sendJson(["success" => false, "message" => "Field not found"], 404);
        }

        $actStmt = $pdo->prepare("SELECT * FROM farming_activities WHERE field_id = ? ORDER BY activity_date DESC");
        $actStmt->execute([$id]);
        $field["activities"] = $actStmt->fetchAll();

        sendJson(["success" => true, "field" => $field]);
    }
    elseif ($action === "create") {
        requireRole($user, ["farmer", "admin"]);

        $farmerId = ($user["role"] === "farmer") ? $user["id"] : (int)($data["farmer_id"] ?? $user["id"]);
        $name = trim($data["name"] ?? "");
        $locationName = trim($data["location_name"] ?? "");
        $lat = !empty($data["latitude"]) ? (float)$data["latitude"] : null;
        $lng = !empty($data["longitude"]) ? (float)$data["longitude"] : null;
        $area = (float)($data["area_hectares"] ?? 1.0);
        $status = trim($data["status"] ?? "active");

        if ($name === "" || $locationName === "") {
            sendJson(["success" => false, "message" => "Field name and location name are required"], 422);
        }

        $stmt = $pdo->prepare("
            INSERT INTO fields (farmer_id, name, location_name, latitude, longitude, area_hectares, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        ");
        $stmt->execute([$farmerId, $name, $locationName, $lat, $lng, $area, $status]);
        $fieldId = (int)$pdo->lastInsertId();

        sendJson(["success" => true, "message" => "Field registered successfully", "field_id" => $fieldId], 201);
    }
    elseif ($action === "add_activity") {
        requireRole($user, ["farmer", "admin"]);

        $fieldId = (int)($data["field_id"] ?? 0);
        $type = trim($data["activity_type"] ?? "");
        $desc = trim($data["description"] ?? "");
        $date = trim($data["activity_date"] ?? date("Y-m-d"));
        $notes = trim($data["notes"] ?? "");

        if ($fieldId <= 0 || $type === "" || $desc === "") {
            sendJson(["success" => false, "message" => "Field ID, activity type and description are required"], 422);
        }

        $stmt = $pdo->prepare("
            INSERT INTO farming_activities (field_id, activity_type, description, activity_date, notes)
            VALUES (?, ?, ?, ?, ?)
        ");
        $stmt->execute([$fieldId, $type, $desc, $date, $notes]);

        sendJson(["success" => true, "message" => "Farming activity logged successfully"]);
    }
    elseif ($action === "activities") {
        $fieldId = (int)($_GET["field_id"] ?? $data["field_id"] ?? 0);
        $stmt = $pdo->prepare("SELECT * FROM farming_activities WHERE field_id = ? ORDER BY activity_date DESC");
        $stmt->execute([$fieldId]);
        sendJson(["success" => true, "activities" => $stmt->fetchAll()]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
