<?php

declare(strict_types=1);

/** @var common\models\User $user */
/** @var string $verifyLink */
?>

    Hello <?= $user->username ?>,

    Follow the link below to verify your email:

<?= $verifyLink ?>