<?php

namespace backend\modules\api\controllers;

use Yii;
use common\models\AgregadoFamiliar;
use common\models\User;
use yii\filters\AccessControl;
use yii\filters\auth\HttpBasicAuth;
use yii\rest\ActiveController;
use yii\web\BadRequestHttpException;
use yii\web\ConflictHttpException;
use yii\web\ForbiddenHttpException;
use yii\web\NotFoundHttpException;

class AgregadosController extends ActiveController
{
    public $modelClass = AgregadoFamiliar::class;

    public function behaviors()
    {
        $behaviors = parent::behaviors();

        // Autenticação sem sessões, como no controlador de Itens.
        $behaviors['authenticator'] = [
            'class' => HttpBasicAuth::class,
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

        // Permissões já definidas no RBAC do SmartLiving.
        $behaviors['access'] = [
            'class' => AccessControl::class,
            'rules' => [
                [
                    'allow' => true,
                    'actions' => ['index', 'view'],
                    'roles' => ['consultarAgregado'],
                ],
                [
                    'allow' => true,
                    'actions' => ['create'],
                    'roles' => ['criarAgregado'],
                ],
                [
                    'allow' => true,
                    'actions' => ['update'],
                    'roles' => ['editarAgregado'],
                ],
                [
                    'allow' => true,
                    'actions' => ['delete'],
                    'roles' => ['eliminarAgregado'],
                ],
            ],
        ];

        return $behaviors;
    }

    public function actions()
    {
        $actions = parent::actions();

        // Substituir os CRUD automáticos pelos nossos,
        // que verificam a pertença ao agregado.
        unset(
            $actions['index'],
            $actions['view'],
            $actions['create'],
            $actions['update'],
            $actions['delete']
        );

        return $actions;
    }

    // GET — Agregado do utilizador autenticado.
    public function actionIndex()
    {
        $agregado = AgregadoFamiliar::doUtilizador(
            (int) Yii::$app->user->id
        );

        return $agregado === null ? [] : [$agregado];
    }

    // GET — Detalhes de um agregado.
    public function actionView($id)
    {
        return $this->obterAgregado($id);
    }

    // POST — Criar um agregado familiar.
    public function actionCreate()
    {
        $utilizadorId = (int) Yii::$app->user->id;

        if (
            AgregadoFamiliar::doUtilizador($utilizadorId) !== null
        ) {
            throw new ConflictHttpException(
                'Já pertences a um agregado familiar.'
            );
        }

        $dados = Yii::$app->request->getBodyParams();

        if (!is_array($dados)) {
            throw new BadRequestHttpException(
                'Dados JSON inválidos.'
            );
        }

        $model = new AgregadoFamiliar();

        // Apenas aceitamos o nome enviado pelo cliente.
        // O gestor será o utilizador autenticado.
        $model->nome = is_string($dados['nome'] ?? null)
            ? trim($dados['nome'])
            : '';

        if (!$model->criarPara($utilizadorId)) {
            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Não foi possível criar o agregado.',
                'detalhes' => $model->getErrors(),
            ];
        }

        Yii::$app->response->setStatusCode(201);

        return $model;
    }

    // PUT — Alterar o nome do agregado.
    public function actionUpdate($id)
    {
        $agregado = $this->obterAgregado($id);
        $this->verificarGestor($agregado);

        $dados = Yii::$app->request->getBodyParams();

        if (!is_array($dados)) {
            throw new BadRequestHttpException(
                'Dados JSON inválidos.'
            );
        }

        // O gestor não pode ser alterado pelo pedido.
        $agregado->nome = is_string($dados['nome'] ?? null)
            ? trim($dados['nome'])
            : '';

        if (!$agregado->save()) {
            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Dados inválidos.',
                'detalhes' => $agregado->getErrors(),
            ];
        }

        return $agregado;
    }

    // DELETE — Eliminar o agregado.
    public function actionDelete($id)
    {
        $agregado = $this->obterAgregado($id);
        $this->verificarGestor($agregado);

        // Reutilizar a eliminação transacional da Web.
        if (!$agregado->eliminarComDados()) {
            throw new ConflictHttpException(
                'Não foi possível eliminar o agregado.'
            );
        }

        Yii::$app->response->setStatusCode(204);

        return null;
    }

    // Procurar apenas o agregado do utilizador atual.
    private function obterAgregado($id): AgregadoFamiliar
    {
        $agregado = AgregadoFamiliar::doUtilizador(
            (int) Yii::$app->user->id
        );

        if (
            $agregado === null ||
            (int) $agregado->id !== (int) $id
        ) {
            throw new NotFoundHttpException(
                'Agregado familiar não encontrado.'
            );
        }

        return $agregado;
    }

    // Verificar se quem faz o pedido é o gestor.
    private function verificarGestor(
        AgregadoFamiliar $agregado
    ): void {
        if (
            (int) $agregado->gestor_id !==
            (int) Yii::$app->user->id
        ) {
            throw new ForbiddenHttpException(
                'Apenas o gestor pode efetuar esta operação.'
            );
        }
    }
}
