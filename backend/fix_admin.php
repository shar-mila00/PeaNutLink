<?php

require_once __DIR__ . "/config/database.php";

$stmt = $pdo->prepare("UPDATE users SET role = 'admin' WHERE email = ?");
$stmt->execute(["admin@peanut.com"]);

echo "Admin role updated successfully for admin@peanut.com\n";
