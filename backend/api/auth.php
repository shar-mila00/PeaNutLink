<?php

require_once __DIR__ . "/helper.php";

$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "";

try {
    if ($action === "login") {
        $email = strtolower(trim($data["email"] ?? ""));
        $password = $data["password"] ?? "";

        if ($email === "" || $password === "") {
            sendJson(["success" => false, "message" => "Email and password are required"], 422);
        }

        $stmt = $pdo->prepare("SELECT id, full_name, email, password_hash, role, phone, status FROM users WHERE email = ? LIMIT 1");
        $stmt->execute([$email]);
        $user = $stmt->fetch();

        if (!$user || !password_verify($password, $user["password_hash"])) {
            sendJson(["success" => false, "message" => "Invalid email or password"], 401);
        }

        if ($user["status"] !== "active") {
            sendJson(["success" => false, "message" => "Your account is inactive"], 403);
        }

        $token = bin2hex(random_bytes(32));
        $tokenHash = hash("sha256", $token);
        $expiresAt = date("Y-m-d H:i:s", time() + (30 * 24 * 60 * 60));

        $tokenStmt = $pdo->prepare("INSERT INTO api_tokens (user_id, token_hash, expires_at) VALUES (?, ?, ?)");
        $tokenStmt->execute([$user["id"], $tokenHash, $expiresAt]);

        unset($user["password_hash"], $user["status"]);

        sendJson([
            "success" => true,
            "message" => "Login successful",
            "token" => $token,
            "expires_at" => $expiresAt,
            "user" => $user
        ], 200);
    }
    elseif ($action === "register") {
        $name = trim($data["full_name"] ?? "");
        $email = strtolower(trim($data["email"] ?? ""));
        $password = $data["password"] ?? "";
        $phone = trim($data["phone"] ?? "");
        $role = trim($data["role"] ?? "farmer");

        // Public register defaults to farmer unless set by admin
        if (!in_array($role, ["farmer", "factory_staff", "driver", "admin"])) {
            $role = "farmer";
        }

        if ($name === "" || $email === "" || $password === "") {
            sendJson(["success" => false, "message" => "Name, email and password are required"], 422);
        }

        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            sendJson(["success" => false, "message" => "Invalid email address"], 422);
        }

        if (strlen($password) < 6) {
            sendJson(["success" => false, "message" => "Password must contain at least 6 characters"], 422);
        }

        $check = $pdo->prepare("SELECT id FROM users WHERE email = ?");
        $check->execute([$email]);
        if ($check->fetch()) {
            sendJson(["success" => false, "message" => "Email is already registered"], 409);
        }

        $passwordHash = password_hash($password, PASSWORD_DEFAULT);

        $stmt = $pdo->prepare("INSERT INTO users (full_name, email, password_hash, phone, role) VALUES (?, ?, ?, ?, ?)");
        $stmt->execute([$name, $email, $passwordHash, $phone !== "" ? $phone : null, $role]);

        $userId = (int)$pdo->lastInsertId();

        sendJson([
            "success" => true,
            "message" => "User registered successfully",
            "user" => [
                "id" => $userId,
                "full_name" => $name,
                "email" => $email,
                "phone" => $phone,
                "role" => $role
            ]
        ], 201);
    }
    elseif ($action === "me") {
        $user = authenticateToken($pdo);
        sendJson(["success" => true, "user" => $user]);
    }
    elseif ($action === "update_profile") {
        $user = authenticateToken($pdo);
        $name = trim($data["full_name"] ?? $user["full_name"]);
        $phone = trim($data["phone"] ?? $user["phone"]);

        $stmt = $pdo->prepare("UPDATE users SET full_name = ?, phone = ? WHERE id = ?");
        $stmt->execute([$name, $phone, $user["id"]]);

        sendJson(["success" => true, "message" => "Profile updated successfully"]);
    }
    elseif ($action === "change_password") {
        $user = authenticateToken($pdo);
        $oldPass = $data["old_password"] ?? "";
        $newPass = $data["new_password"] ?? "";

        if ($oldPass === "" || $newPass === "") {
            sendJson(["success" => false, "message" => "Old and new password required"], 422);
        }

        $stmt = $pdo->prepare("SELECT password_hash FROM users WHERE id = ?");
        $stmt->execute([$user["id"]]);
        $curr = $stmt->fetch();

        if (!password_verify($oldPass, $curr["password_hash"])) {
            sendJson(["success" => false, "message" => "Incorrect current password"], 401);
        }

        $newHash = password_hash($newPass, PASSWORD_DEFAULT);
        $up = $pdo->prepare("UPDATE users SET password_hash = ? WHERE id = ?");
        $up->execute([$newHash, $user["id"]]);

        sendJson(["success" => true, "message" => "Password changed successfully"]);
    }
    elseif ($action === "list_users") {
        $user = authenticateToken($pdo);
        requireRole($user, ["admin"]);

        $roleFilter = $_GET["role"] ?? $data["role"] ?? "";
        if ($roleFilter !== "") {
            $stmt = $pdo->prepare("SELECT id, full_name, email, role, phone, status, created_at FROM users WHERE role = ? ORDER BY id DESC");
            $stmt->execute([$roleFilter]);
        } else {
            $stmt = $pdo->query("SELECT id, full_name, email, role, phone, status, created_at FROM users ORDER BY id DESC");
        }

        sendJson(["success" => true, "users" => $stmt->fetchAll()]);
    }
    elseif ($action === "update_user_status") {
        $user = authenticateToken($pdo);
        requireRole($user, ["admin"]);

        $targetId = (int)($data["user_id"] ?? 0);
        $status = trim($data["status"] ?? "active");

        if (!in_array($status, ["active", "inactive"])) {
            sendJson(["success" => false, "message" => "Invalid status"], 422);
        }

        $stmt = $pdo->prepare("UPDATE users SET status = ? WHERE id = ?");
        $stmt->execute([$status, $targetId]);

        sendJson(["success" => true, "message" => "User status updated to $status"]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid authentication action: $action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
