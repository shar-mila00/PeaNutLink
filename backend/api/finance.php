<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list_payments";

try {
    if ($action === "list_advances") {
        if ($user["role"] === "farmer") {
            $stmt = $pdo->prepare("
                SELECT a.*, u.full_name as farmer_name, c.contract_code
                FROM advances a
                JOIN users u ON a.farmer_id = u.id
                LEFT JOIN contracts c ON a.contract_id = c.id
                WHERE a.farmer_id = ?
                ORDER BY a.id DESC
            ");
            $stmt->execute([$user["id"]]);
        } else {
            $stmt = $pdo->prepare("
                SELECT a.*, u.full_name as farmer_name, c.contract_code
                FROM advances a
                JOIN users u ON a.farmer_id = u.id
                LEFT JOIN contracts c ON a.contract_id = c.id
                ORDER BY a.id DESC
            ");
            $stmt->execute();
        }
        sendJson(["success" => true, "advances" => $stmt->fetchAll()]);
    }
    elseif ($action === "create_advance") {
        requireRole($user, ["admin"]);

        $farmerId = (int)($data["farmer_id"] ?? 0);
        $contractId = !empty($data["contract_id"]) ? (int)$data["contract_id"] : null;
        $amount = (float)($data["amount"] ?? 0);
        $date = trim($data["advance_date"] ?? date("Y-m-d"));
        $notes = trim($data["notes"] ?? "");

        if ($farmerId <= 0 || $amount <= 0) {
            sendJson(["success" => false, "message" => "Farmer ID and valid advance amount required"], 422);
        }

        $stmt = $pdo->prepare("
            INSERT INTO advances (farmer_id, contract_id, amount, advance_date, status, notes)
            VALUES (?, ?, ?, ?, 'paid', ?)
        ");
        $stmt->execute([$farmerId, $contractId, $amount, $date, $notes]);

        sendJson(["success" => true, "message" => "Advance recorded successfully", "advance_id" => $pdo->lastInsertId()], 201);
    }
    elseif ($action === "list_payments") {
        if ($user["role"] === "farmer") {
            $stmt = $pdo->prepare("
                SELECT p.*, u.full_name as farmer_name, d.delivery_code, d.net_weight_kg
                FROM payments p
                JOIN users u ON p.farmer_id = u.id
                JOIN deliveries d ON p.delivery_id = d.id
                WHERE p.farmer_id = ?
                ORDER BY p.id DESC
            ");
            $stmt->execute([$user["id"]]);
        } else {
            $stmt = $pdo->prepare("
                SELECT p.*, u.full_name as farmer_name, d.delivery_code, d.net_weight_kg
                FROM payments p
                JOIN users u ON p.farmer_id = u.id
                JOIN deliveries d ON p.delivery_id = d.id
                ORDER BY p.id DESC
            ");
            $stmt->execute();
        }
        sendJson(["success" => true, "payments" => $stmt->fetchAll()]);
    }
    elseif ($action === "get_payment") {
        $id = (int)($_GET["id"] ?? $data["id"] ?? 0);
        $stmt = $pdo->prepare("
            SELECT p.*, u.full_name as farmer_name, u.email as farmer_email, u.phone as farmer_phone,
                   d.delivery_code, d.net_weight_kg, d.delivery_date
            FROM payments p
            JOIN users u ON p.farmer_id = u.id
            JOIN deliveries d ON p.delivery_id = d.id
            WHERE p.id = ?
            LIMIT 1
        ");
        $stmt->execute([$id]);
        $payment = $stmt->fetch();

        if (!$payment) {
            sendJson(["success" => false, "message" => "Payment record not found"], 404);
        }

        $txStmt = $pdo->prepare("
            SELECT pt.*, u.full_name as recorded_by_name
            FROM payment_transactions pt
            JOIN users u ON pt.recorded_by = u.id
            WHERE pt.payment_id = ?
            ORDER BY pt.id DESC
        ");
        $txStmt->execute([$id]);
        $payment["transactions"] = $txStmt->fetchAll();

        sendJson(["success" => true, "payment" => $payment]);
    }
    elseif ($action === "create_payment") {
        requireRole($user, ["admin", "factory_staff"]);

        $deliveryId = (int)($data["delivery_id"] ?? 0);
        $farmerId = (int)($data["farmer_id"] ?? 0);
        $grossAmount = (float)($data["gross_amount"] ?? 0);
        $deductions = (float)($data["deductions"] ?? 0);
        $bonusPenalty = (float)($data["bonus_penalty"] ?? 0);
        $netAmount = max(0.0, ($grossAmount - $deductions) + $bonusPenalty);
        $method = trim($data["payment_method"] ?? "Bank Transfer");
        $status = trim($data["payment_status"] ?? "pending");
        $refNo = trim($data["reference_no"] ?? "");
        $notes = trim($data["notes"] ?? "");

        if ($deliveryId <= 0 || $grossAmount <= 0) {
            sendJson(["success" => false, "message" => "Delivery ID and gross amount are required"], 422);
        }

        // Prevent duplicate payment for same delivery
        $chk = $pdo->prepare("SELECT id, payment_code FROM payments WHERE delivery_id = ?");
        $chk->execute([$deliveryId]);
        if ($chk->fetch()) {
            sendJson(["success" => false, "message" => "Payment has already been created for this delivery"], 409);
        }

        // Auto-fetch farmer_id if missing from delivery
        if ($farmerId <= 0) {
            $dStmt = $pdo->prepare("SELECT farmer_id FROM deliveries WHERE id = ?");
            $dStmt->execute([$deliveryId]);
            $del = $dStmt->fetch();
            if ($del) $farmerId = (int)$del["farmer_id"];
        }

        $code = "PAY-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);

        $pdo->beginTransaction();

        $stmt = $pdo->prepare("
            INSERT INTO payments
            (delivery_id, farmer_id, payment_code, gross_amount, deductions, bonus_penalty, net_amount, amount, payment_status, payment_method, payment_date, reference_no, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?, ?)
        ");
        $stmt->execute([
            $deliveryId, $farmerId, $code, $grossAmount, $deductions, $bonusPenalty, $netAmount, $netAmount, $status, $method, $refNo !== "" ? $refNo : null, $notes !== "" ? $notes : null
        ]);
        $paymentId = (int)$pdo->lastInsertId();

        // If status is paid/completed, log transaction
        if ($status === "paid" || $status === "completed") {
            $txCode = "TXN-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);
            $txStmt = $pdo->prepare("
                INSERT INTO payment_transactions (payment_id, transaction_code, amount_paid, payment_method, reference_no, notes, recorded_by)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            ");
            $txStmt->execute([$paymentId, $txCode, $netAmount, $method, $refNo !== "" ? $refNo : null, "Initial payment settlement", $user["id"]]);
        }

        $pdo->commit();

        sendJson(["success" => true, "message" => "Payment record created successfully", "payment_id" => $paymentId, "payment_code" => $code], 201);
    }
    elseif ($action === "record_transaction") {
        requireRole($user, ["admin", "factory_staff"]);

        $paymentId = (int)($data["payment_id"] ?? 0);
        $amountPaid = (float)($data["amount_paid"] ?? 0);
        $method = trim($data["payment_method"] ?? "Bank Transfer");
        $refNo = trim($data["reference_no"] ?? "");
        $notes = trim($data["notes"] ?? "");

        if ($paymentId <= 0 || $amountPaid <= 0) {
            sendJson(["success" => false, "message" => "Payment ID and valid amount paid required"], 422);
        }

        $pStmt = $pdo->prepare("SELECT net_amount FROM payments WHERE id = ?");
        $pStmt->execute([$paymentId]);
        $pay = $pStmt->fetch();
        if (!$pay) {
            sendJson(["success" => false, "message" => "Payment record not found"], 404);
        }

        $txCode = "TXN-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);

        $pdo->beginTransaction();

        $txStmt = $pdo->prepare("
            INSERT INTO payment_transactions (payment_id, transaction_code, amount_paid, payment_method, reference_no, notes, recorded_by)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        ");
        $txStmt->execute([$paymentId, $txCode, $amountPaid, $method, $refNo !== "" ? $refNo : null, $notes !== "" ? $notes : null, $user["id"]]);

        // Check total paid vs net amount
        $sumStmt = $pdo->prepare("SELECT COALESCE(SUM(amount_paid), 0) as total_paid FROM payment_transactions WHERE payment_id = ?");
        $sumStmt->execute([$paymentId]);
        $totalPaid = (float)$sumStmt->fetch()["total_paid"];

        $newStatus = ($totalPaid >= (float)$pay["net_amount"]) ? "paid" : "partially_paid";
        $upd = $pdo->prepare("UPDATE payments SET payment_status = ? WHERE id = ?");
        $upd->execute([$newStatus, $paymentId]);

        $pdo->commit();

        sendJson(["success" => true, "message" => "Payment transaction recorded successfully", "payment_status" => $newStatus, "total_paid" => $totalPaid]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid finance action: $action"], 400);
    }
} catch (Throwable $e) {
    if ($pdo->inTransaction()) {
        $pdo->rollBack();
    }
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
