<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        $statusFilter = trim($_GET["status"] ?? $data["status"] ?? "");

        $query = "
            SELECT t.*,
                   h.order_code,
                   COALESCE(u_farmer.full_name, u_farmer_h.full_name) as farmer_name,
                   u_driver.full_name as driver_name,
                   v.vehicle_number, v.model as vehicle_model
            FROM transport_requests t
            LEFT JOIN harvest_orders h ON t.harvest_order_id = h.id
            LEFT JOIN users u_farmer ON t.farmer_id = u_farmer.id
            LEFT JOIN users u_farmer_h ON h.farmer_id = u_farmer_h.id
            LEFT JOIN users u_driver ON t.driver_id = u_driver.id
            LEFT JOIN vehicles v ON t.vehicle_id = v.id
            WHERE 1=1
        ";
        $params = [];

        if ($user["role"] === "driver") {
            $query .= " AND t.driver_id = ?";
            $params[] = $user["id"];
        } elseif ($user["role"] === "farmer") {
            $query .= " AND (t.farmer_id = ? OR h.farmer_id = ?)";
            $params[] = $user["id"];
            $params[] = $user["id"];
        }

        if ($statusFilter !== "") {
            $query .= " AND t.status = ?";
            $params[] = $statusFilter;
        }

        $query .= " ORDER BY t.id DESC";

        $stmt = $pdo->prepare($query);
        $stmt->execute($params);

        sendJson(["success" => true, "transport_requests" => $stmt->fetchAll()]);
    }
    elseif ($action === "get") {
        $id = (int)($_GET["id"] ?? $data["id"] ?? 0);

        $stmt = $pdo->prepare("
            SELECT t.*,
                   h.order_code,
                   COALESCE(u_farmer.full_name, u_farmer_h.full_name) as farmer_name,
                   u_driver.full_name as driver_name, u_driver.phone as driver_phone,
                   v.vehicle_number, v.model as vehicle_model, v.capacity_kg
            FROM transport_requests t
            LEFT JOIN harvest_orders h ON t.harvest_order_id = h.id
            LEFT JOIN users u_farmer ON t.farmer_id = u_farmer.id
            LEFT JOIN users u_farmer_h ON h.farmer_id = u_farmer_h.id
            LEFT JOIN users u_driver ON t.driver_id = u_driver.id
            LEFT JOIN vehicles v ON t.vehicle_id = v.id
            WHERE t.id = ?
            LIMIT 1
        ");
        $stmt->execute([$id]);
        $transport = $stmt->fetch();

        if (!$transport) {
            sendJson(["success" => false, "message" => "Transport request not found"], 404);
        }

        sendJson(["success" => true, "transport_request" => $transport]);
    }
    elseif ($action === "create") {
        requireRole($user, ["farmer", "factory_staff", "admin"]);

        $harvestOrderId = !empty($data["harvest_order_id"]) ? (int)$data["harvest_order_id"] : null;
        $farmerId = ($user["role"] === "farmer") ? $user["id"] : (!empty($data["farmer_id"]) ? (int)$data["farmer_id"] : null);
        $pickupLoc = trim($data["pickup_location"] ?? "");
        $deliveryLoc = trim($data["delivery_location"] ?? "");
        $expQty = (float)($data["expected_quantity_kg"] ?? 0);
        $pickupDate = !empty($data["requested_pickup_date"]) ? trim($data["requested_pickup_date"]) : date("Y-m-d");
        $instructions = trim($data["additional_instructions"] ?? "");
        $driverId = !empty($data["driver_id"]) ? (int)$data["driver_id"] : null;
        $vehicleId = !empty($data["vehicle_id"]) ? (int)$data["vehicle_id"] : null;
        $factoryUserId = ($user["role"] === "factory_staff" || $user["role"] === "admin") ? $user["id"] : null;

        if ($pickupLoc === "" || $deliveryLoc === "") {
            sendJson(["success" => false, "message" => "Pickup location and delivery location are required"], 422);
        }

        // If harvest order is given, auto-populate expected quantity & farmer if missing
        if ($harvestOrderId) {
            $hStmt = $pdo->prepare("SELECT farmer_id, expected_quantity_kg FROM harvest_orders WHERE id = ?");
            $hStmt->execute([$harvestOrderId]);
            $hOrder = $hStmt->fetch();
            if ($hOrder) {
                if (!$farmerId) $farmerId = (int)$hOrder["farmer_id"];
                if ($expQty <= 0) $expQty = (float)$hOrder["expected_quantity_kg"];
            }
        }

        if (!$farmerId && $user["role"] === "farmer") {
            $farmerId = $user["id"];
        }

        $code = "TRP-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);
        $status = ($user["role"] === "farmer") ? "pending" : ($driverId ? "assigned" : "approved");

        $stmt = $pdo->prepare("
            INSERT INTO transport_requests
            (harvest_order_id, farmer_id, driver_id, vehicle_id, factory_user_id, transport_code, pickup_location, delivery_location, expected_quantity_kg, requested_pickup_date, additional_instructions, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ");
        $stmt->execute([
            $harvestOrderId, $farmerId, $driverId, $vehicleId, $factoryUserId,
            $code, $pickupLoc, $deliveryLoc, $expQty, $pickupDate, $instructions, $status
        ]);
        $transportId = (int)$pdo->lastInsertId();

        if ($driverId) {
            $daStmt = $pdo->prepare("INSERT INTO driver_assignments (transport_request_id, driver_id, vehicle_id, assigned_by) VALUES (?, ?, ?, ?)");
            $daStmt->execute([$transportId, $driverId, $vehicleId, $user["id"]]);
        }

        sendJson(["success" => true, "message" => "Transport request submitted successfully", "transport_id" => $transportId, "transport_code" => $code], 201);
    }
    elseif ($action === "approve") {
        requireRole($user, ["admin", "factory_staff"]);
        $id = (int)($data["id"] ?? 0);

        if ($id <= 0) {
            sendJson(["success" => false, "message" => "Transport ID required"], 422);
        }

        $stmt = $pdo->prepare("UPDATE transport_requests SET status = 'approved' WHERE id = ?");
        $stmt->execute([$id]);

        sendJson(["success" => true, "message" => "Transport request approved"]);
    }
    elseif ($action === "reject") {
        requireRole($user, ["admin", "factory_staff"]);
        $id = (int)($data["id"] ?? 0);
        $reason = trim($data["rejection_reason"] ?? "Request rejected by management");

        if ($id <= 0) {
            sendJson(["success" => false, "message" => "Transport ID required"], 422);
        }

        $stmt = $pdo->prepare("UPDATE transport_requests SET status = 'rejected', rejection_reason = ? WHERE id = ?");
        $stmt->execute([$reason, $id]);

        sendJson(["success" => true, "message" => "Transport request rejected"]);
    }
    elseif ($action === "assign_driver") {
        requireRole($user, ["admin", "factory_staff"]);

        $id = (int)($data["id"] ?? 0);
        $driverId = (int)($data["driver_id"] ?? 0);
        $vehicleId = !empty($data["vehicle_id"]) ? (int)$data["vehicle_id"] : null;

        if ($id <= 0 || $driverId <= 0) {
            sendJson(["success" => false, "message" => "Transport ID and Driver ID are required"], 422);
        }

        // If vehicle ID not explicitly provided, fetch assigned vehicle of driver
        if (!$vehicleId) {
            $vStmt = $pdo->prepare("SELECT id FROM vehicles WHERE driver_id = ? LIMIT 1");
            $vStmt->execute([$driverId]);
            $veh = $vStmt->fetch();
            if ($veh) $vehicleId = (int)$veh["id"];
        }

        $pdo->beginTransaction();

        $stmt = $pdo->prepare("UPDATE transport_requests SET driver_id = ?, vehicle_id = ?, status = 'assigned' WHERE id = ?");
        $stmt->execute([$driverId, $vehicleId, $id]);

        $daStmt = $pdo->prepare("INSERT INTO driver_assignments (transport_request_id, driver_id, vehicle_id, assigned_by) VALUES (?, ?, ?, ?)");
        $daStmt->execute([$id, $driverId, $vehicleId, $user["id"]]);

        $pdo->commit();

        sendJson(["success" => true, "message" => "Driver and vehicle assigned successfully"]);
    }
    elseif ($action === "update_status") {
        requireRole($user, ["driver", "admin", "factory_staff"]);

        $id = (int)($data["id"] ?? 0);
        $status = trim($data["status"] ?? "");
        $notes = trim($data["driver_notes"] ?? "");

        $allowedStatuses = ["pending", "approved", "rejected", "assigned", "picked_up", "in_transit", "delivered", "cancelled"];
        if (!in_array($status, $allowedStatuses, true)) {
            sendJson(["success" => false, "message" => "Invalid transport status: $status"], 422);
        }

        // Drivers can only update transport assigned to them
        if ($user["role"] === "driver") {
            $chk = $pdo->prepare("SELECT id FROM transport_requests WHERE id = ? AND driver_id = ?");
            $chk->execute([$id, $user["id"]]);
            if (!$chk->fetch()) {
                sendJson(["success" => false, "message" => "You are not authorized to update this transport assignment"], 403);
            }
        }

        $pickupTimeSql = ($status === "picked_up") ? ", pickup_time = NOW()" : "";
        $deliveryTimeSql = ($status === "delivered") ? ", delivery_time = NOW()" : "";
        $notesSql = ($notes !== "") ? ", driver_notes = ?" : "";

        $sql = "UPDATE transport_requests SET status = ? $pickupTimeSql $deliveryTimeSql $notesSql WHERE id = ?";
        $stmt = $pdo->prepare($sql);

        if ($notes !== "") {
            $stmt->execute([$status, $notes, $id]);
        } else {
            $stmt->execute([$status, $id]);
        }

        if ($status === "delivered") {
            $trGet = $pdo->prepare("SELECT harvest_order_id FROM transport_requests WHERE id = ?");
            $trGet->execute([$id]);
            $trRow = $trGet->fetch();
            if ($trRow && !empty($trRow["harvest_order_id"])) {
                $hUpd = $pdo->prepare("UPDATE harvest_orders SET status = 'completed' WHERE id = ?");
                $hUpd->execute([$trRow["harvest_order_id"]]);
            }
        }

        sendJson(["success" => true, "message" => "Transport status updated to " . str_replace("_", " ", $status)]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid transport action: $action"], 400);
    }
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
