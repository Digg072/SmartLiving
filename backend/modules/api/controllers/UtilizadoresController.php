<?php

namespace backend\modules\api\controllers;

use Yii;
use common\models\User;
use common\models\UserProfile;
use common\models\AgregadoFamiliar;
use common\models\MembroAgregado;
use frontend\models\PerfilForm;
use yii\filters\AccessControl;
use yii\filters\auth\HttpBasicAuth;
use yii\rest\ActiveController;
use yii\web\BadRequestHttpException;
use yii\web\ConflictHttpException;
use yii\web\ForbiddenHttpException;
use yii\web\NotFoundHttpException;
use frontend\models\SignupForm;
use yii\web\ServerErrorHttpException;

class UtilizadoresController extends ActiveController
{
    public $modelClass = User::class;

    public function behaviors()
    {
        $behaviors = parent::behaviors();

        $behaviors['authenticator'] = [
            'class' => HttpBasicAuth::class,
            'except' => ['create'],
            'auth' => static function ($username, $password) {
                $user = User::findByUsername($username);

                if (
                    $user !== null &&
                    $user->validatePassword($password)
                ) {
                    return $user;
                }

                return null;
            },
        ];

        $behaviors['access'] = [
            'class' => AccessControl::class,
            'rules' => [
                [
                    'allow' => true,
                    'actions' => ['create'],
                    'roles' => ['?'],
                ],
                [
                    'allow' => true,
                    'actions' => ['index', 'view', 'update', 'delete'],
                    'roles' => ['gerirProprioPerfil'],
                ],
            ],
        ];

        return $behaviors;
    }

    public function actions()
    {
        $actions = parent::actions();

        unset(
            $actions['index'],
            $actions['view'],
            $actions['create'],
            $actions['update'],
            $actions['delete']
        );

        return $actions;
    }

    // GET — Consultar a própria conta.
    public function actionIndex()
    {
        return [$this->dadosUtilizador($this->utilizadorAtual())];
    }

    // GET — Consultar a própria conta por ID.
    public function actionView($id)
    {
        $user = $this->utilizadorAtual();

        if ((string) $id !== (string) $user->id) {
            throw new NotFoundHttpException(
                'Utilizador não encontrado.'
            );
        }

        return $this->dadosUtilizador($user);
    }

    // PUT — Atualizar os dados da própria conta.
    public function actionUpdate($id)
    {
        $user = $this->utilizadorAtual();

        if ((string) $id !== (string) $user->id) {
            throw new NotFoundHttpException(
                'Utilizador não encontrado.'
            );
        }

        $dados = Yii::$app->request->getBodyParams();

        if (!is_array($dados)) {
            throw new BadRequestHttpException(
                'Dados JSON inválidos.'
            );
        }

        $campos = ['nome', 'username', 'email', 'telefone'];

        if (empty(array_intersect($campos, array_keys($dados)))) {
            throw new BadRequestHttpException(
                'Não foram enviados dados para atualizar.'
            );
        }

        foreach ($campos as $campo) {
            if (
                array_key_exists($campo, $dados) &&
                $dados[$campo] !== null &&
                !is_string($dados[$campo])
            ) {
                throw new BadRequestHttpException(
                    'Valor inválido para o campo ' . $campo . '.'
                );
            }
        }

        $perfil = UserProfile::findOne([
            'user_id' => $user->id,
        ]);

        if ($perfil === null) {
            $perfil = new UserProfile();
            $perfil->user_id = $user->id;
        }

        $model = new PerfilForm();
        $model->userId = (int) $user->id;

        // Valores atuais, para permitir atualizar apenas
        // alguns campos de cada vez.
        $model->nome = $perfil->nome;
        $model->username = $user->username;
        $model->email = $user->email;
        $model->telefone = $perfil->telefone;

        // Carregar apenas os campos permitidos.
        $permitidos = array_intersect_key(
            $dados,
            array_flip($campos)
        );

        $model->load($permitidos, '');

        if (!$model->validate()) {
            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Dados inválidos.',
                'detalhes' => $model->getErrors(),
            ];
        }

        $transacao = Yii::$app->db->beginTransaction();

        try {
            $user->username = $model->username;
            $user->email = $model->email;

            $perfil->nome = $model->nome;
            $perfil->telefone = $model->telefone !== ''
                ? $model->telefone
                : null;

            if (!$user->save(false) || !$perfil->save(false)) {
                throw new \RuntimeException(
                    'Não foi possível atualizar o perfil.'
                );
            }

            $transacao->commit();

            return $this->dadosUtilizador($user);

        } catch (\Throwable $e) {
            if ($transacao->getIsActive()) {
                $transacao->rollBack();
            }

            throw $e;
        }
    }

    // DELETE — Soft Delete da própria conta.
    public function actionDelete($id)
    {
        $user = $this->utilizadorAtual();

        if ((string) $id !== (string) $user->id) {
            throw new NotFoundHttpException(
                'Utilizador não encontrado.'
            );
        }

        $roles = Yii::$app->authManager->getRolesByUser(
            (int) $user->id
        );

        if (isset($roles['administrador'])) {
            throw new ForbiddenHttpException(
                'Não é possível eliminar uma conta administradora.'
            );
        }

        $eGestor = AgregadoFamiliar::find()
            ->where(['gestor_id' => $user->id])
            ->exists();

        $eMembro = MembroAgregado::find()
            ->where(['utilizador_id' => $user->id])
            ->exists();

        if ($eGestor || $eMembro) {
            throw new ConflictHttpException(
                'Antes de eliminar a conta, deves sair ou eliminar o agregado familiar.'
            );
        }

        $user->status = User::STATUS_DELETED;

        if (!$user->save(false, ['status'])) {
            throw new \RuntimeException(
                'Não foi possível eliminar a conta.'
            );
        }

        Yii::$app->response->setStatusCode(204);

        return null;
    }

    // Obter o utilizador autenticado.
    private function utilizadorAtual(): User
    {
        $user = User::findIdentity(
            (int) Yii::$app->user->id
        );

        if ($user === null) {
            throw new NotFoundHttpException(
                'Utilizador não encontrado.'
            );
        }

        return $user;
    }

    // Devolver apenas os dados públicos do próprio perfil.
    private function dadosUtilizador(User $user): array
    {
        $perfil = UserProfile::findOne([
            'user_id' => $user->id,
        ]);

        return [
            'id' => (int) $user->id,
            'username' => $user->username,
            'email' => $user->email,
            'nome' => $perfil?->nome,
            'telefone' => $perfil?->telefone,
        ];
    }


    public function actionCreate()
    {
        $dados = Yii::$app->request->getBodyParams();

        if (!is_array($dados)) {
            throw new BadRequestHttpException(
                'Dados JSON inválidos.'
            );
        }

        // Campos aceites para o registo.
        $campos = ['nome', 'username', 'email', 'password'];

        foreach ($campos as $campo) {
            if (
                array_key_exists($campo, $dados) &&
                !is_string($dados[$campo])
            ) {
                throw new BadRequestHttpException(
                    'Valor inválido para o campo ' . $campo . '.'
                );
            }
        }

        $model = new SignupForm();

        // Ignorar campos que não pertencem ao formulário.
        $model->load(
            array_intersect_key($dados, array_flip($campos)),
            ''
        );

        if (!$model->validate()) {
            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Dados de registo inválidos.',
                'detalhes' => $model->getErrors(),
            ];
        }

        $frontendBaseUrl =
            Yii::$app->params['frontendBaseUrl'] ?? null;

        if (
            !is_string($frontendBaseUrl) ||
            !filter_var($frontendBaseUrl, FILTER_VALIDATE_URL)
        ) {
            throw new ServerErrorHttpException(
                'O endereço do Front-Office não está configurado.'
            );
        }

        // Reutilizar o registo do Front-Office.
        $emailEnviado = $model->signup(
            Yii::$app->mailer,
            Yii::$app->params['supportEmail'],
            Yii::$app->name,
            $frontendBaseUrl
        );

        // A segunda validação também é feita pelo SignupForm.
        if ($emailEnviado === null) {
            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Dados de registo inválidos.',
                'detalhes' => $model->getErrors(),
            ];
        }

        // O utilizador está inativo até confirmar o email.
        $user = User::findOne([
            'username' => $model->username,
        ]);

        if ($user === null) {
            throw new ServerErrorHttpException(
                'Não foi possível concluir o registo.'
            );
        }

        Yii::$app->response->setStatusCode(201);

        return [
            'id' => (int) $user->id,
            'emailEnviado' => (bool) $emailEnviado,
            'mensagem' => $emailEnviado
                ? 'Conta criada. Confirma o email antes de iniciar sessão.'
                : 'Conta criada, mas o email de verificação não foi enviado. Solicita o reenvio no Front-Office.',
        ];
    }
}