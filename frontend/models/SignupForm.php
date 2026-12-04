<?php

declare(strict_types=1);

namespace frontend\models;

use common\models\User;
use Yii;
use yii\base\Model;
use yii\mail\MailerInterface;
use common\models\Despensa;
use common\models\UserProfile;

/**
 * Signup form
 */
class SignupForm extends Model
{
    public string $username = '';
    public string $email = '';
    public string $password = '';
    public $nome;
    /**
     * {@inheritdoc}
     */
    public function rules(): array
    {
        return [
            ['username', 'trim'],
            ['username', 'required'],
            ['username', 'unique', 'targetClass' => User::class, 'message' => 'This username has already been taken.'],
            ['username', 'string', 'min' => 2, 'max' => 255],

            ['email', 'trim'],
            ['email', 'required'],
            ['email', 'email'],
            ['email', 'string', 'max' => 255],
            ['email', 'unique', 'targetClass' => User::class, 'message' => 'This email address has already been taken.'],

            ['password', 'required'],
            ['password', 'string', 'min' => Yii::$app->params['user.passwordMinLength']],

            [['nome'], 'trim'],
            [['nome'], 'required'],
            [['nome'], 'string', 'max' => 150],
        ];
    }

    /**
     * Signs user up.
     *
     * @param MailerInterface $mailer the mailer component.
     * @param string $supportEmail the support email address.
     * @param string $appName the application name.
     *
     * @return bool|null whether the creating new account was successful and email was sent.
     */
    public function signup(MailerInterface $mailer, string $supportEmail, string $appName, ?string $frontendBaseUrl = null): bool|null
    {
        if (!$this->validate()) {
            return null;
        }

        $user = new User();

        $user->username = $this->username;
        $user->email = $this->email;

        $user->setPassword($this->password);
        $user->generateAuthKey();
        $user->generateEmailVerificationToken();


        if (!$user->save()) {
            return false;
        }

        $perfil = new UserProfile();

        $perfil->user_id = $user->id;
        $perfil->nome = $this->nome;
        $perfil->telefone = null;

        if (!$perfil->save()) {
            throw new \RuntimeException(
                'Não foi possível criar o perfil do utilizador.'
            );
        }

        // Atribuir a role de utilizador após criar a conta.
        $auth = Yii::$app->authManager;
        $role = $auth->getRole('utilizador');

        if ($role === null) {
            throw new \RuntimeException(
                'Role utilizador não encontrada. Executa php yii rbac/init.'
            );
        }

        $auth->assign($role, $user->getId());

        Despensa::garantirPessoal((int) $user->id);

        return $this->sendEmail(
            $mailer,
            $user,
            $supportEmail,
            $appName,
            $frontendBaseUrl
        );
    }

    /**
     * Sends confirmation email to user.
     *
     * @param MailerInterface $mailer the mailer component.
     * @param User $user user model to which the email should be sent.
     * @param string $supportEmail the support email address.
     * @param string $appName the application name.
     *
     * @return bool whether the email was sent.
     */
    protected function sendEmail(
        MailerInterface $mailer,
        User $user,
        string $supportEmail,
        string $appName,
        ?string $frontendBaseUrl = null
    ): bool {
        if ($frontendBaseUrl === null) {
            // Registo realizado diretamente pelo Front-Office.
            $verifyLink = Yii::$app->urlManager->createAbsoluteUrl([
                'site/verify-email',
                'token' => $user->verification_token,
            ]);
        } else {
            // Registo realizado através da API.
            $verifyLink = $frontendBaseUrl . '?' . http_build_query([
                    'r' => 'site/verify-email',
                    'token' => $user->verification_token,
                ]);
        }

        return $mailer
            ->compose(
                ['html' => 'emailVerify-html', 'text' => 'emailVerify-text'],
                [
                    'user' => $user,
                    'verifyLink' => $verifyLink,
                ]
            )
            ->setFrom([$supportEmail => $appName . ' robot'])
            ->setTo($this->email)
            ->setSubject('Account registration at ' . $appName)
            ->send();
    }
}
