<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        $search = trim($_GET["search"] ?? $data["search"] ?? "");
        $farmerIdFilter = !empty($_GET["farmer_id"]) ? (int)$_GET["farmer_id"] : (!empty($data["farmer_id"]) ? (int)$data["farmer_id"] : 0);
        $dateFilter = trim($_GET["date"] ?? $data["date"] ?? "");

        $query = "
            SELECT d.*,
                   u_farmer.full_name as farmer_name,
                   u_factory.full_name as factory_staff_name,
                   u_driver.full_name as driver_name,
                   v.vehicle_number,
                   tr.transport_code, tr.expected_quantity_kg as expected_quantity_kg,
                   q.quality_grade, q.quality_status, q.accepted_quantity_kg, q.rejected_quantity_kg, q.moisture_content_pct
            FROM deliveries d
            LEFT JOIN users u_farmer ON d.farmer_id = u_farmer.id
            LEFT JOIN users u_factory ON d.factory_user_id = u_factory.id
            LEFT JOIN users u_driver ON d.driver_id = u_driver.id
            LEFT JOIN vehicles v ON d.vehicle_id = v.id
            LEFT JOIN transport_requests tr ON d.transport_request_id = tr.id
            LEFT JOIN quality_records q ON q.delivery_id = d.id
            WHERE 1=1
        ";
        $params = [];

        if ($user["role"] === "farmer") {
            $query .= " AND d.farmer_id = ?";
            $params[] = $user["id"];
        } elseif ($farmerIdFilter > 0) {
            $query .= " AND d.farmer_id = ?";
            $params[] = $farmerIdFilter;
        }

        if ($search !== "") {
            $query .= " AND (d.delivery_code LIKE ? OR tr.transport_code LIKE ? OR u_farmer.full_name LIKE ?)";
            $sTerm = "%$search%";
            $params = array_merge($params, [$sTerm, $sTerm, $sTerm]);
        }

        if ($dateFilter !== "") {
            $query .= " AND DATE(d.delivery_date) = ?";
            $params[] = $dateFilter;
        }

        $query .= " ORDER BY d.id DESC";

        $stmt = $pdo->prepare($query);
        $stmt->execute($params);

        sendJson(["success" => true, "deliveries" => $stmt->fetchAll()]);
    }
    elseif ($action === "get") {
        $id = (int)($_GET["id"] ?? $data["id"] ?? 0);

        $stmt = $pdo->prepare("
            SELECT d.*,
                   u_farmer.full_name as farmer_name, u_farmer.email as farmer_email, u_farmer.phone as farmer_phone,
                   u_factory.full_name as factory_staff_name,
                   u_driver.full_name as driver_name,
                   v.vehicle_number, v.model as vehicle_model,
                   tr.transport_code, tr.pickup_location, tr.delivery_location, tr.expected_quantity_kg
            FROM deliveries d
            LEFT JOIN users u_farmer ON d.farmer_id = u_farmer.id
            LEFT JOIN users u_factory ON d.factory_user_id = u_factory.id
            LEFT JOIN users u_driver ON d.driver_id = u_driver.id
            LEFT JOIN vehicles v ON d.vehicle_id = v.id
            LEFT JOIN transport_requests tr ON d.transport_request_id = tr.id
            WHERE d.id = ?
            LIMIT 1
        ");
        $stmt->execute([$id]);
        $delivery = $stmt->fetch();

        if (!$delivery) {
            sendJson(["success" => false, "message" => "Delivery record not found"], 404);
        }

        // Quality inspection record
        $qStmt = $pdo->prepare("SELECT * FROM quality_records WHERE delivery_id = ?");
        $qStmt->execute([$id]);
        $delivery["quality_record"] = $qStmt->fetch() ?: null;

        // Linked agricultural fields
        $dfStmt = $pdo->prepare("
            SELECT df.*, f.name as field_name, f.location_name, f.area_hectares
            FROM delivery_fields df
            JOIN fields f ON df.field_id = f.id
            WHERE df.delivery_id = ?
        ");
        $dfStmt->execute([$id]);
        $delivery["linked_fields"] = $dfStmt->fetchAll();

        sendJson(["success" => true, "delivery" => $delivery]);
    }
    elseif ($action === "create") {
        requireRole($user, ["factory_staff", "admin"]);

        $transportId = (int)($data["transport_request_id"] ?? 0);
        $farmerId = !empty($data["farmer_id"]) ? (int)$data["farmer_id"] : null;
        $driverId = !empty($data["driver_id"]) ? (int)$data["driver_id"] : null;
        $vehicleId = !empty($data["vehicle_id"]) ? (int)$data["vehicle_id"] : null;

        $grossWt = (float)($data["gross_weight_kg"] ?? 0);
        $tareWt = (float)($data["tare_weight_kg"] ?? 0);
        $netWt = $grossWt - $tareWt;
        $unit = trim($data["measurement_unit"] ?? "kg");
        $notes = trim($data["notes"] ?? "");
        $factoryUserId = $user["id"];

        if ($transportId <= 0 || $grossWt <= 0 || $netWt <= 0) {
            sendJson(["success" => false, "message" => "Transport ID and valid gross/tare weights are required"], 422);
        }

        // 1. Prevent duplicate delivery confirmations
        $chk = $pdo->prepare("SELECT id, delivery_code FROM deliveries WHERE transport_request_id = ?");
        $chk->execute([$transportId]);
        $existing = $chk->fetch();
        if ($existing) {
            sendJson(["success" => false, "message" => "Delivery already confirmed for this transport request (" . $existing["delivery_code"] . ")"], 409);
        }

        // 2. Fetch missing transport metadata if not supplied
        $trStmt = $pdo->prepare("SELECT farmer_id, driver_id, vehicle_id FROM transport_requests WHERE id = ?");
        $trStmt->execute([$transportId]);
        $trInfo = $trStmt->fetch();

        if (!$trInfo) {
            sendJson(["success" => false, "message" => "Invalid transport request ID"], 404);
        }

        if (!$farmerId) $farmerId = (int)$trInfo["farmer_id"];
        if (!$driverId) $driverId = !empty($trInfo["driver_id"]) ? (int)$trInfo["driver_id"] : null;
        if (!$vehicleId) $vehicleId = !empty($trInfo["vehicle_id"]) ? (int)$trInfo["vehicle_id"] : null;

        if (!$farmerId) {
            sendJson(["success" => false, "message" => "Farmer account missing for this delivery"], 422);
        }

        $code = "DEL-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);

        $pdo->beginTransaction();

        $stmt = $pdo->prepare("
            INSERT INTO deliveries
            (transport_request_id, factory_user_id, farmer_id, driver_id, vehicle_id, delivery_code, gross_weight_kg, tare_weight_kg, net_weight_kg, measurement_unit, delivery_status, notes, delivery_date)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'received', ?, NOW())
        ");
        $stmt->execute([
            $transportId, $factoryUserId, $farmerId, $driverId, $vehicleId, $code, $grossWt, $tareWt, $netWt, $unit, $notes
        ]);
        $deliveryId = (int)$pdo->lastInsertId();

        // Update transport status to 'delivered' and harvest order to 'completed'
        $tStmt = $pdo->prepare("UPDATE transport_requests SET status = 'delivered', delivery_time = NOW() WHERE id = ?");
        $tStmt->execute([$transportId]);

        $trGet = $pdo->prepare("SELECT harvest_order_id FROM transport_requests WHERE id = ?");
        $trGet->execute([$transportId]);
        $trRow = $trGet->fetch();
        if ($trRow && !empty($trRow["harvest_order_id"])) {
            $hUpd = $pdo->prepare("UPDATE harvest_orders SET status = 'completed' WHERE id = ?");
            $hUpd->execute([$trRow["harvest_order_id"]]);
        }

        $pdo->commit();

        sendJson(["success" => true, "message" => "Delivery recorded successfully", "delivery_id" => $deliveryId, "delivery_code" => $code], 201);
    }
    elseif ($action === "update") {
        requireRole($user, ["factory_staff", "admin"]);

        $id = (int)($data["id"] ?? 0);
        $grossWt = (float)($data["gross_weight_kg"] ?? 0);
        $tareWt = (float)($data["tare_weight_kg"] ?? 0);
        $netWt = $grossWt - $tareWt;
        $notes = trim($data["notes"] ?? "");
        $status = trim($data["delivery_status"] ?? "received");

        if ($id <= 0 || $grossWt <= 0 || $netWt <= 0) {
            sendJson(["success" => false, "message" => "Delivery ID and valid weights are required"], 422);
        }

        $stmt = $pdo->prepare("
            UPDATE deliveries
            SET gross_weight_kg = ?, tare_weight_kg = ?, net_weight_kg = ?, notes = ?, delivery_status = ?
            WHERE id = ?
        ");
        $stmt->execute([$grossWt, $tareWt, $netWt, $notes, $status, $id]);

        sendJson(["success" => true, "message" => "Delivery record updated successfully"]);
    }
    elseif ($action === "record_quality") {
        requireRole($user, ["factory_staff", "admin"]);

        $deliveryId = (int)($data["delivery_id"] ?? 0);
        $moisture = (float)($data["moisture_content_pct"] ?? 0);
        $aflatoxin = (float)($data["aflatoxin_ppb"] ?? 0);
        $defect = (float)($data["defect_rate_pct"] ?? 0);
        $accepted = (float)($data["accepted_quantity_kg"] ?? 0);
        $rejected = (float)($data["rejected_quantity_kg"] ?? 0);
        $grade = trim($data["quality_grade"] ?? "A");
        $qualityStatus = trim($data["quality_status"] ?? "accepted");
        $notes = trim($data["inspection_notes"] ?? "");
        $rejectionReasons = trim($data["rejection_reasons"] ?? "");
        $inspectorId = $user["id"];

        if ($deliveryId <= 0) {
            sendJson(["success" => false, "message" => "Delivery ID is required"], 422);
        }

        if (!in_array($grade, ["A", "B", "C", "REJECTED"], true)) {
            sendJson(["success" => false, "message" => "Invalid quality grade"], 422);
        }

        $pdo->beginTransaction();

        $stmt = $pdo->prepare("
            INSERT INTO quality_records
            (delivery_id, inspector_user_id, moisture_content_pct, aflatoxin_ppb, defect_rate_pct, accepted_quantity_kg, rejected_quantity_kg, quality_grade, quality_status, rejection_reasons, inspection_notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
            moisture_content_pct = VALUES(moisture_content_pct),
            aflatoxin_ppb = VALUES(aflatoxin_ppb),
            defect_rate_pct = VALUES(defect_rate_pct),
            accepted_quantity_kg = VALUES(accepted_quantity_kg),
            rejected_quantity_kg = VALUES(rejected_quantity_kg),
            quality_grade = VALUES(quality_grade),
            quality_status = VALUES(quality_status),
            rejection_reasons = VALUES(rejection_reasons),
            inspection_notes = VALUES(inspection_notes)
        ");
        $stmt->execute([
            $deliveryId, $inspectorId, $moisture, $aflatoxin, $defect, $accepted, $rejected, $grade, $qualityStatus, $rejectionReasons, $notes
        ]);

        // Update delivery status to 'inspected'
        $uDel = $pdo->prepare("UPDATE deliveries SET delivery_status = 'inspected' WHERE id = ?");
        $uDel->execute([$deliveryId]);

        $pdo->commit();

        sendJson(["success" => true, "message" => "Quality inspection recorded successfully"]);
    }
    elseif ($action === "link_fields") {
        requireRole($user, ["factory_staff", "admin", "farmer"]);

        $deliveryId = (int)($data["delivery_id"] ?? 0);
        $fieldContributions = $data["field_contributions"] ?? [];

        if ($deliveryId <= 0 || !is_array($fieldContributions) || empty($fieldContributions)) {
            sendJson(["success" => false, "message" => "Delivery ID and at least one field contribution required"], 422);
        }

        $dStmt = $pdo->prepare("SELECT net_weight_kg FROM deliveries WHERE id = ?");
        $dStmt->execute([$deliveryId]);
        $del = $dStmt->fetch();

        if (!$del) {
            sendJson(["success" => false, "message" => "Delivery not found"], 404);
        }

        $netWeight = (float)$del["net_weight_kg"];
        $sumFieldQty = 0.0;

        foreach ($fieldContributions as $fc) {
            $sumFieldQty += (float)($fc["quantity_kg"] ?? 0);
        }

        if (abs($sumFieldQty - $netWeight) > 0.5) {
            sendJson([
                "success" => false,
                "message" => "Sum of field quantities (" . round($sumFieldQty, 2) . " kg) must equal total delivery net weight (" . round($netWeight, 2) . " kg)"
            ], 422);
        }

        $pdo->beginTransaction();

        $delPrev = $pdo->prepare("DELETE FROM delivery_fields WHERE delivery_id = ?");
        $delPrev->execute([$deliveryId]);

        $insStmt = $pdo->prepare("
            INSERT INTO delivery_fields (delivery_id, field_id, quantity_kg, notes)
            VALUES (?, ?, ?, ?)
        ");

        foreach ($fieldContributions as $fc) {
            $fId = (int)($fc["field_id"] ?? 0);
            $qKg = (float)($fc["quantity_kg"] ?? 0);
            $fNotes = trim($fc["notes"] ?? "");
            if ($fId > 0 && $qKg > 0) {
                $insStmt->execute([$deliveryId, $fId, $qKg, $fNotes !== "" ? $fNotes : null]);
            }
        }

        $pdo->commit();

        sendJson(["success" => true, "message" => "Delivery field associations saved successfully"]);
    }
    elseif ($action === "field_deliveries") {
        $fieldId = (int)($_GET["field_id"] ?? $data["field_id"] ?? 0);

        if ($fieldId <= 0) {
            sendJson(["success" => false, "message" => "Field ID required"], 422);
        }

        $stmt = $pdo->prepare("
            SELECT df.quantity_kg as field_quantity_kg, df.notes as field_notes,
                   d.id as delivery_id, d.delivery_code, d.delivery_date, d.net_weight_kg as total_delivery_net_kg,
                   u_farmer.full_name as farmer_name,
                   q.quality_grade, q.accepted_quantity_kg
            FROM delivery_fields df
            JOIN deliveries d ON df.delivery_id = d.id
            LEFT JOIN users u_farmer ON d.farmer_id = u_farmer.id
            LEFT JOIN quality_records q ON q.delivery_id = d.id
            WHERE df.field_id = ?
            ORDER BY d.delivery_date DESC
        ");
        $stmt->execute([$fieldId]);
        $fieldDeliveries = $stmt->fetchAll();

        $totStmt = $pdo->prepare("SELECT COALESCE(SUM(quantity_kg), 0) as total_field_delivered_kg FROM delivery_fields WHERE field_id = ?");
        $totStmt->execute([$fieldId]);
        $totalFieldDelivered = (float)$totStmt->fetch()["total_field_delivered_kg"];

        sendJson([
            "success" => true,
            "field_id" => $fieldId,
            "total_delivered_kg" => $totalFieldDelivered,
            "deliveries" => $fieldDeliveries
        ]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid delivery action: $action"], 400);
    }
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
