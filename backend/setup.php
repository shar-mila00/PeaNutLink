<?php

$host = "localhost";
$username = "root";
$password = "";

try {
    $pdo = new PDO("mysql:host=$host;charset=utf8mb4", $username, $password, [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION
    ]);

    $sql = file_get_contents(__DIR__ . "/database.sql");
    $pdo->exec($sql);

    echo "Database setup completed successfully.\n";
} catch (PDOException $e) {
    echo "Database setup error: " . $e->getMessage() . "\n";
}
