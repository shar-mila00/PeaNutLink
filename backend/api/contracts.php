<?php

require_once __DIR__ . "/helper.php";

$user = authenticateToken($pdo);
$data = getJsonInput();
$action = $_GET["action"] ?? $data["action"] ?? "list";

try {
    if ($action === "list") {
        if ($user["role"] === "farmer") {
            $stmt = $pdo->prepare("
                SELECT c.*, u.full_name as farmer_name, m.mrli_code, m.chemical_test_passed, m.max_residue_limit_ppm
                FROM contracts c
                JOIN users u ON c.farmer_id = u.id
                LEFT JOIN mrli_records m ON m.contract_id = c.id
                WHERE c.farmer_id = ?
                ORDER BY c.id DESC
            ");
            $stmt->execute([$user["id"]]);
        } else {
            $stmt = $pdo->query("
                SELECT c.*, u.full_name as farmer_name, m.mrli_code, m.chemical_test_passed, m.max_residue_limit_ppm
                FROM contracts c
                JOIN users u ON c.farmer_id = u.id
                LEFT JOIN mrli_records m ON m.contract_id = c.id
                ORDER BY c.id DESC
            ");
        }
        sendJson(["success" => true, "contracts" => $stmt->fetchAll()]);
    }
    elseif ($action === "get") {
        $id = (int)($_GET["id"] ?? $data["id"] ?? 0);
        $stmt = $pdo->prepare("
            SELECT c.*, u.full_name as farmer_name, u.email as farmer_email, u.phone as farmer_phone
            FROM contracts c
            JOIN users u ON c.farmer_id = u.id
            WHERE c.id = ?
            LIMIT 1
        ");
        $stmt->execute([$id]);
        $contract = $stmt->fetch();

        if (!$contract) {
            sendJson(["success" => false, "message" => "Contract not found"], 404);
        }

        $mrliStmt = $pdo->prepare("SELECT * FROM mrli_records WHERE contract_id = ?");
        $mrliStmt->execute([$id]);
        $contract["mrli_records"] = $mrliStmt->fetchAll();

        sendJson(["success" => true, "contract" => $contract]);
    }
    elseif ($action === "create") {
        requireRole($user, ["admin"]);

        $farmerId = (int)($data["farmer_id"] ?? 0);
        $title = trim($data["title"] ?? "");
        $agreedQty = (float)($data["agreed_quantity"] ?? 0);
        $startDate = trim($data["start_date"] ?? "");
        $endDate = trim($data["end_date"] ?? "");
        $pricePerKg = (float)($data["price_per_kg"] ?? 0);
        $notes = trim($data["notes"] ?? "");

        if ($farmerId <= 0 || $title === "" || $agreedQty <= 0 || $startDate === "" || $endDate === "" || $pricePerKg <= 0) {
            sendJson(["success" => false, "message" => "All required contract fields must be provided"], 422);
        }

        $code = "CTR-" . date("Y") . "-" . str_pad(mt_rand(1, 9999), 4, "0", STR_PAD_LEFT);

        $stmt = $pdo->prepare("
            INSERT INTO contracts (contract_code, farmer_id, title, agreed_quantity, start_date, end_date, price_per_kg, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        ");
        $stmt->execute([$code, $farmerId, $title, $agreedQty, $startDate, $endDate, $pricePerKg, $notes]);
        $contractId = (int)$pdo->lastInsertId();

        // Optional MRLI creation if provided
        if (!empty($data["mrli_code"])) {
            $mrliCode = trim($data["mrli_code"]);
            $passed = !empty($data["chemical_test_passed"]) ? 1 : 0;
            $mrlPpm = (float)($data["max_residue_limit_ppm"] ?? 0.0100);
            $mrliNotes = trim($data["mrli_notes"] ?? "");
            $testDate = !empty($data["test_date"]) ? trim($data["test_date"]) : date("Y-m-d");

            $mrliStmt = $pdo->prepare("
                INSERT INTO mrli_records (contract_id, mrli_code, chemical_test_passed, test_date, max_residue_limit_ppm, notes)
                VALUES (?, ?, ?, ?, ?, ?)
            ");
            $mrliStmt->execute([$contractId, $mrliCode, $passed, $testDate, $mrlPpm, $mrliNotes]);
        }

        sendJson(["success" => true, "message" => "Contract created successfully", "contract_id" => $contractId, "contract_code" => $code], 201);
    }
    elseif ($action === "update_status") {
        requireRole($user, ["admin"]);
        $id = (int)($data["id"] ?? 0);
        $status = trim($data["status"] ?? "");
        if (!in_array($status, ["active", "completed", "cancelled"])) {
            sendJson(["success" => false, "message" => "Invalid status"], 422);
        }

        $stmt = $pdo->prepare("UPDATE contracts SET status = ? WHERE id = ?");
        $stmt->execute([$status, $id]);
        sendJson(["success" => true, "message" => "Contract status updated"]);
    }
    elseif ($action === "add_mrli") {
        requireRole($user, ["admin"]);
        $contractId = (int)($data["contract_id"] ?? 0);
        $mrliCode = trim($data["mrli_code"] ?? "");
        $passed = !empty($data["chemical_test_passed"]) ? 1 : 0;
        $mrlPpm = (float)($data["max_residue_limit_ppm"] ?? 0.0100);
        $testDate = !empty($data["test_date"]) ? trim($data["test_date"]) : date("Y-m-d");
        $notes = trim($data["notes"] ?? "");

        if ($contractId <= 0 || $mrliCode === "") {
            sendJson(["success" => false, "message" => "Contract ID and MRLI code are required"], 422);
        }

        $stmt = $pdo->prepare("
            INSERT INTO mrli_records (contract_id, mrli_code, chemical_test_passed, test_date, max_residue_limit_ppm, notes)
            VALUES (?, ?, ?, ?, ?, ?)
        ");
        $stmt->execute([$contractId, $mrliCode, $passed, $testDate, $mrlPpm, $notes]);
        sendJson(["success" => true, "message" => "MRLI record added successfully"]);
    }
    else {
        sendJson(["success" => false, "message" => "Invalid action"], 400);
    }
} catch (Throwable $e) {
    sendJson(["success" => false, "message" => "Error: " . $e->getMessage()], 500);
}
