<?php

header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type, Authorization");

if ($_SERVER["REQUEST_METHOD"] === "OPTIONS") {
    http_response_code(204);
    exit;
}

require_once __DIR__ . "/../config/database.php";

function sendJson($data, $statusCode = 200) {
    http_response_code($statusCode);
    echo json_encode($data);
    exit;
}

function getJsonInput() {
    $raw = file_get_contents("php://input");
    $data = json_decode($raw, true);
    return is_array($data) ? $data : [];
}

function authenticateToken($pdo) {
    $token = "";

    // 1. Check Authorization Header
    $headers = getallheaders();
    $authHeader = $headers["Authorization"] ?? $headers["authorization"] ?? "";
    if (preg_match('/Bearer\s+(.*)$/i', $authHeader, $matches)) {
        $token = trim($matches[1]);
    }

    // 2. Check GET or POST input
    if ($token === "") {
        $token = $_GET["token"] ?? "";
    }
    if ($token === "") {
        $input = getJsonInput();
        $token = $input["token"] ?? "";
    }

    if ($token === "") {
        sendJson(["success" => false, "message" => "Authentication token missing"], 401);
    }

    $tokenHash = hash("sha256", $token);

    $stmt = $pdo->prepare("
        SELECT u.id, u.full_name, u.email, u.role, u.phone, u.status, t.expires_at
        FROM api_tokens t
        JOIN users u ON t.user_id = u.id
        WHERE t.token_hash = ? AND t.expires_at > NOW() AND u.status = 'active'
        LIMIT 1
    ");
    $stmt->execute([$tokenHash]);
    $user = $stmt->fetch();

    if (!$user) {
        sendJson(["success" => false, "message" => "Invalid or expired token"], 401);
    }

    return $user;
}

function requireRole($user, array $allowedRoles) {
    if (!in_array($user["role"], $allowedRoles, true)) {
        sendJson(["success" => false, "message" => "Permission denied for user role: " . $user["role"]], 403);
    }
}
