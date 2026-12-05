<?php

function testLogin($email, $password) {
    $_SERVER["REQUEST_METHOD"] = "POST";
    $_GET["action"] = "login";

    // Set php://input simulation by requiring
    $input = json_encode(["email" => $email, "password" => $password]);
    file_put_contents(__DIR__ . "/test_input.json", $input);
}

echo "Testing Database tables...\n";
require_once __DIR__ . "/config/database.php";
$stmt = $pdo->query("SHOW TABLES");
print_r($stmt->fetchAll(PDO::FETCH_COLUMN));
