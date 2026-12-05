<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        requireRole($user, ["admin", "factory_staff"]);

        $search = trim($_GET["search"] ?? $data["search"] ?? "");
        $status = trim($_GET["status"] ?? $data["status"] ?? "");

        $query = "
            SELECT u.id, u.full_name, u.email, u.phone, u.status as account_status, u.created_at,
                   d.license_number, d.status as driver_status, d.notes,
                   v.id as vehicle_id, v.vehicle_number, v.model as vehicle_model, v.capacity_kg
            FROM users u
            LEFT JOIN driver_details d ON d.user_id = u.id
            LEFT JOIN vehicles v ON (v.driver_id = u.id OR d.vehicle_id = v.id)
            WHERE u.role = 'driver'
        ";
        $params = [];

        if ($search !== "") {
            $query .= " AND (u.full_name LIKE ? OR u.email LIKE ? OR u.phone LIKE ? OR d.license_number LIKE ?)";
            $searchTerm = "%$search%";
            $params = array_merge($params, [$searchTerm, $searchTerm, $searchTerm, $searchTerm]);
        }

        if ($status !== "") {
            $query .= " AND u.status = ?";
            $params[] = $status;
        }

        $query .= " ORDER BY u.id DESC";

        $stmt = $pdo->prepare($query);
        $stmt->execute($params);
        $drivers = $stmt->fetchAll();

        sendJson(["success" => true, "drivers" => $drivers]);
    }
    elseif ($action === "get") {
        requireRole($user, ["admin", "factory_staff", "driver"]);
        $driverId = (int)($_GET["id"] ?? $data["id"] ?? ($user["role"] === "driver" ? $user["id"] : 0));

        if ($driverId <= 0) {
            sendJson(["success" => false, "message" => "Driver ID required"], 422);
        }

        $stmt = $pdo->prepare("
            SELECT u.id, u.full_name, u.email, u.phone, u.status as account_status, u.created_at,
                   d.license_number, d.status as driver_status, d.notes,
                   v.id as vehicle_id, v.vehicle_number, v.model as vehicle_model, v.capacity_kg
            FROM users u
            LEFT JOIN driver_details d ON d.user_id = u.id
            LEFT JOIN vehicles v ON (v.driver_id = u.id OR d.vehicle_id = v.id)
            WHERE u.id = ? AND u.role = 'driver'
            LIMIT 1
        ");
        $stmt->execute([$driverId]);
        $driver = $stmt->fetch();

        if (!$driver) {
            sendJson(["success" => false, "message" => "Driver not found"], 404);
        }

        // Fetch driver assignment history
        $histStmt = $pdo->prepare("
            SELECT da.*, tr.transport_code, tr.pickup_location, tr.delivery_location, tr.status as transport_status,
                   u_admin.full_name as assigned_by_name
            FROM driver_assignments da
            JOIN transport_requests tr ON da.transport_request_id = tr.id
            LEFT JOIN users u_admin ON da.assigned_by = u_admin.id
            WHERE da.driver_id = ?
            ORDER BY da.id DESC
        ");
        $histStmt->execute([$driverId]);
        $driver["assignment_history"] = $histStmt->fetchAll();

        sendJson(["success" => true, "driver" => $driver]);
    }
    elseif ($action === "available") {
        requireRole($user, ["admin", "factory_staff"]);

        $stmt = $pdo->query("
            SELECT u.id, u.full_name, u.phone, d.license_number, v.vehicle_number, v.model as vehicle_model
            FROM users u
            LEFT JOIN driver_details d ON d.user_id = u.id
            LEFT JOIN vehicles v ON (v.driver_id = u.id OR d.vehicle_id = v.id)
            WHERE u.role = 'driver' AND u.status = 'active'
            ORDER BY u.full_name ASC
        ");
        sendJson(["success" => true, "drivers" => $stmt->fetchAll()]);
    }
    elseif ($action === "create") {
        requireRole($user, ["admin"]);

        $name = trim($data["full_name"] ?? "");
        $email = strtolower(trim($data["email"] ?? ""));
        $password = $data["password"] ?? "Password123";
        $phone = trim($data["phone"] ?? "");
        $license = trim($data["license_number"] ?? "");
        $vehicleId = !empty($data["vehicle_id"]) ? (int)$data["vehicle_id"] : null;
        $notes = trim($data["notes"] ?? "");

        if ($name === "" || $email === "" || $license === "") {
            sendJson(["success" => false, "message" => "Name, email and license number are required"], 422);
        }

        // Check duplicate email
        $check = $pdo->prepare("SELECT id FROM users WHERE email = ?");
        $check->execute([$email]);
        if ($check->fetch()) {
            sendJson(["success" => false, "message" => "Email already registered"], 409);
        }

        $passwordHash = password_hash($password, PASSWORD_DEFAULT);

        $pdo->beginTransaction();

        $stmt = $pdo->prepare("INSERT INTO users (full_name, email, password_hash, role, phone, status) VALUES (?, ?, ?, 'driver', ?, 'active')");
        $stmt->execute([$name, $email, $passwordHash, $phone !== "" ? $phone : null]);
        $driverUserId = (int)$pdo->lastInsertId();

        $dStmt = $pdo->prepare("INSERT INTO driver_details (user_id, license_number, vehicle_id, status, notes) VALUES (?, ?, ?, 'active', ?)");
        $dStmt->execute([$driverUserId, $license, $vehicleId, $notes]);

        if ($vehicleId) {
            $vStmt = $pdo->prepare("UPDATE vehicles SET driver_id = ? WHERE id = ?");
            $vStmt->execute([$driverUserId, $vehicleId]);
        }

        $pdo->commit();

        sendJson(["success" => true, "message" => "Driver registered successfully", "driver_id" => $driverUserId], 201);
    }
    elseif ($action === "update") {
        requireRole($user, ["admin"]);

        $driverId = (int)($data["id"] ?? $data["user_id"] ?? 0);
        $name = trim($data["full_name"] ?? "");
        $phone = trim($data["phone"] ?? "");
        $license = trim($data["license_number"] ?? "");
        $status = trim($data["status"] ?? "active");
        $vehicleId = !empty($data["vehicle_id"]) ? (int)$data["vehicle_id"] : null;
        $notes = trim($data["notes"] ?? "");

        if ($driverId <= 0 || $name === "" || $license === "") {
            sendJson(["success" => false, "message" => "Driver ID, name and license number are required"], 422);
        }

        $pdo->beginTransaction();

        $uStmt = $pdo->prepare("UPDATE users SET full_name = ?, phone = ?, status = ? WHERE id = ? AND role = 'driver'");
        $uStmt->execute([$name, $phone, $status, $driverId]);

        $dStmt = $pdo->prepare("
            INSERT INTO driver_details (user_id, license_number, vehicle_id, status, notes)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
            license_number = VALUES(license_number),
            vehicle_id = VALUES(vehicle_id),
            status = VALUES(status),
            notes = VALUES(notes)
        ");
        $dStmt->execute([$driverId, $license, $vehicleId, $status, $notes]);

        if ($vehicleId) {
            $vStmt = $pdo->prepare("UPDATE vehicles SET driver_id = ? WHERE id = ?");
            $vStmt->execute([$driverId, $vehicleId]);
        }

        $pdo->commit();

        sendJson(["success" => true, "message" => "Driver profile updated successfully"]);
    }
    elseif ($action === "toggle_status") {
        requireRole($user, ["admin"]);
        $driverId = (int)($data["id"] ?? 0);
        $status = trim($data["status"] ?? "active");

        if (!in_array($status, ["active", "inactive"])) {
            sendJson(["success" => false, "message" => "Invalid status"], 422);
        }

        $stmt = $pdo->prepare("UPDATE users SET status = ? WHERE id = ? AND role = 'driver'");
        $stmt->execute([$status, $driverId]);

        $dStmt = $pdo->prepare("UPDATE driver_details SET status = ? WHERE user_id = ?");
        $dStmt->execute([$status, $driverId]);

        sendJson(["success" => true, "message" => "Driver status updated to $status"]);
    }
    elseif ($action === "vehicles") {
        requireRole($user, ["admin", "factory_staff"]);

        $stmt = $pdo->query("
            SELECT v.*, u.full_name as driver_name
            FROM vehicles v
            LEFT JOIN users u ON v.driver_id = u.id
            ORDER BY v.id DESC
        ");
        sendJson(["success" => true, "vehicles" => $stmt->fetchAll()]);
    }
    elseif ($action === "create_vehicle") {
        requireRole($user, ["admin"]);

        $number = trim($data["vehicle_number"] ?? "");
        $model = trim($data["model"] ?? "");
        $capacity = (float)($data["capacity_kg"] ?? 0);
        $driverId = !empty($data["driver_id"]) ? (int)$data["driver_id"] : null;
        $notes = trim($data["notes"] ?? "");

        if ($number === "" || $model === "" || $capacity <= 0) {
            sendJson(["success" => false, "message" => "Vehicle number, model and valid capacity required"], 422);
        }

        $stmt = $pdo->prepare("INSERT INTO vehicles (vehicle_number, model, capacity_kg, driver_id, notes) VALUES (?, ?, ?, ?, ?)");
        $stmt->execute([$number, $model, $capacity, $driverId, $notes]);

        sendJson(["success" => true, "message" => "Vehicle added successfully", "vehicle_id" => $pdo->lastInsertId()], 201);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid driver action: $action"], 400);
    }
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
