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
use common\models\MembroAgregado;
use common\models\UserProfile;
use frontend\models\AdicionarMembroForm;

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
                [
                    'allow' => true,
                    'actions' => ['membros'],
                    'roles' => ['consultarAgregado'],
                ],
                [
                    'allow' => true,
                    'actions' => ['adicionar-membro'],
                    'roles' => ['adicionarMembroAgregado'],
                ],
                [
                    'allow' => true,
                    'actions' => ['remover-membro'],
                    'roles' => ['removerMembroAgregado'],
                ],
                [
                    'allow' => true,
                    'actions' => ['sair'],
                    'roles' => ['sairAgregado'],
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

    protected function verbs()
    {
        return array_merge(parent::verbs(), [
            'membros' => ['GET'],
            'adicionar-membro' => ['POST'],
            'remover-membro' => ['DELETE'],
            'sair' => ['POST'],
        ]);
    }

    public function actionMembros($id)
    {
        $agregado = $this->obterAgregado($id);

        $membros = User::find()
            ->alias('u')
            ->select([
                'user_id' => 'u.id',
                'u.username',
                'nome' => new \yii\db\Expression(
                    'COALESCE(p.nome, u.username)'
                ),
            ])
            ->innerJoin(
                ['m' => MembroAgregado::tableName()],
                'm.utilizador_id = u.id'
            )
            ->leftJoin(
                ['p' => UserProfile::tableName()],
                'p.user_id = u.id'
            )
            ->where([
                'm.agregado_id' => $agregado->id,
            ])
            ->orderBy([
                'u.username' => SORT_ASC,
            ])
            ->asArray()
            ->all();

        foreach ($membros as &$membro) {

            $membro['papel'] =
                (int) $membro['user_id'] ===
                (int) $agregado->gestor_id
                    ? 'gestor'
                    : 'membro';
        }

        unset($membro);

        return $membros;
    }

    public function actionAdicionarMembro($id)
    {
        $agregado = $this->obterAgregado($id);

        $this->verificarGestor($agregado);

        $dados = Yii::$app->request->getBodyParams();

        if (!is_string($dados['username'] ?? null)) {

            throw new BadRequestHttpException(
                'Nome de utilizador inválido.'
            );
        }

        $model = new AdicionarMembroForm();

        $model->username = $dados['username'];

        if (!$model->adicionar((int) $agregado->id)) {

            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Não foi possível adicionar o membro.',
                'detalhes' => $model->getErrors(),
            ];
        }

        $utilizador = User::find()
            ->where(['username' => $model->username])
            ->one();

        Yii::$app->response->setStatusCode(201);

        return [
            'agregado_id' => (int) $agregado->id,
            'user_id' => (int) $utilizador->id,
            'username' => $utilizador->username,
        ];
    }

    public function actionRemoverMembro($id, $userId)
    {
        $agregado = $this->obterAgregado($id);

        $this->verificarGestor($agregado);

        if (!$agregado->retirarMembro((int) $userId)) {

            throw new ConflictHttpException(
                'Não foi possível remover este membro.'
            );
        }

        Yii::$app->response->setStatusCode(204);

        return null;
    }

    public function actionSair($id)
    {
        $agregado = $this->obterAgregado($id);

        $utilizadorId = (int) Yii::$app->user->id;

        if ((int) $agregado->gestor_id === $utilizadorId) {

            throw new ForbiddenHttpException(
                'O gestor não pode sair do agregado.'
            );
        }

        if (!$agregado->retirarMembro($utilizadorId)) {

            throw new ConflictHttpException(
                'Não foi possível sair do agregado.'
            );
        }

        Yii::$app->response->setStatusCode(204);

        return null;
    }
}
