<?php

declare(strict_types=1);

/** @var yii\web\View $this */
/** @var frontend\models\PasswordResetRequestForm $model */

use yii\bootstrap5\ActiveForm;
use yii\helpers\Html;

$this->title = 'Recuperar palavra-passe';
$this->params['meta_description'] = 'Recupera o acesso à tua conta SmartLiving.';
?>

<div class="site-request-password-reset sl-auth d-flex justify-content-center align-items-center py-5">
    <div class="sl-auth-card">

        <div class="text-center mb-4">
            <h1 class="h4 fw-bold mb-2">
                <?= Html::encode($this->title) ?>
            </h1>

            <p class="sl-auth-subtitle mb-0">
                Introduz o teu email para receberes um link
                de recuperação da palavra-passe.
            </p>
        </div>

        <?php $form = ActiveForm::begin([
                'id' => 'request-password-reset-form',
        ]); ?>

        <?= $form->field($model, 'email')
                ->input('email', [
                        'autofocus' => true,
                        'autocomplete' => 'email',
                        'placeholder' => 'exemplo@email.com',
                ])
                ->label('Email') ?>

        <?= Html::submitButton('Enviar link de recuperação', [
                'class' => 'btn sl-auth-button w-100 mt-2',
                'name' => 'reset-button',
        ]) ?>

        <?php ActiveForm::end(); ?>

        <div class="sl-auth-footer text-center mt-4">
            Lembraste-te da palavra-passe?
            <?= Html::a(
                    'Inicia sessão aqui',
                    ['/site/login'],
                    ['class' => 'fw-semibold']
            ) ?>
        </div>

    </div>
</div>
