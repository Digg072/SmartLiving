<?php

declare(strict_types=1);

use yii\helpers\Html;

/** @var common\models\User $user */
/** @var string $verifyLink */
?>

<div class="verify-email">
    <p>Hello <?= Html::encode($user->username) ?>,</p>

    <p>Follow the link below to verify your email:</p>

    <p>
        <?= Html::a(Html::encode($verifyLink), $verifyLink) ?>
    </p>
</div>