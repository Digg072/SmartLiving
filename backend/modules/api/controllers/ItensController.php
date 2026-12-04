<?php

namespace backend\modules\api\controllers;

use Yii;
use common\models\Despensa;
use common\models\ItemDespensa;
use common\models\User;
use yii\data\ActiveDataProvider;
use yii\filters\AccessControl;
use yii\filters\auth\HttpBasicAuth;
use yii\rest\ActiveController;
use yii\web\NotFoundHttpException;
use common\components\NotificadorMqtt;

class ItensController extends ActiveController
{
    public $modelClass = ItemDespensa::class;

    public function behaviors()
    {
        $behaviors = parent::behaviors();

        // Autenticação HTTP Basic.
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

        // Autorização através do RBAC já existente.
       $behaviors['access'] = [
            'class' => AccessControl::class,
            'rules' => [
                [
                    'allow' => true,
                    'actions' => ['index', 'view'],
                    'roles' => ['consultarItens'],
                ],
                [
                    'allow' => true,
                    'actions' => ['create'],
                    'roles' => ['criarItem'],
                ],
                [
                    'allow' => true,
                    'actions' => ['update'],
                    'roles' => ['editarItem'],
                ],
                [
                    'allow' => true,
                    'actions' => ['delete'],
                    'roles' => ['eliminarItem'],
                ],
            ],
        ];

        return $behaviors;
    }

    public function actions()
    {
        $actions = parent::actions();

        // Desativar temporariamente as ações automáticas.
        // Implementaremos os restantes CRUD com controlo
        // da despensa e histórico de stock.
        unset(
            $actions['index'],
            $actions['view'],
            $actions['create'],
            $actions['update'],
            $actions['delete']
        );

        return $actions;
    }

    // GET: consultar os itens da despensa ativa.
    public function actionIndex()
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        return new ActiveDataProvider([
            'query' => ItemDespensa::find()
                ->where(['despensa_id' => $despensa->id])
                ->orderBy(['nome' => SORT_ASC]),
        ]);
    }

    // GET: consultar um item específico.
    public function actionView($id)
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        $item = ItemDespensa::find()
            ->where([
                'id' => $id,
                'despensa_id' => $despensa->id,
            ])
            ->one();

        if ($item === null) {
            throw new NotFoundHttpException(
                'Item não encontrado nesta despensa.'
            );
        }

        return $item;
    }


    public function actionCreate()
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        $dados = Yii::$app->request->getBodyParams();

        if (!is_array($dados)) {
            throw new \yii\web\BadRequestHttpException(
                'Dados JSON inválidos.'
            );
        }

        $model = new ItemDespensa();
        $model->load($dados, '');

        // A despensa é sempre determinada pelo servidor.
        $model->despensa_id = $despensa->id;

        // Permitir selecionar explicitamente um item existente.
        $itemSelecionadoId = null;

        if (
            isset($dados['itemExistenteId']) &&
            $dados['itemExistenteId'] !== ''
        ) {
            $itemSelecionadoId = filter_var(
                $dados['itemExistenteId'],
                FILTER_VALIDATE_INT
            );

            if (
                $itemSelecionadoId === false ||
                $itemSelecionadoId < 1
            ) {
                throw new \yii\web\BadRequestHttpException(
                    'ID de item existente inválido.'
                );
            }

            $existente = ItemDespensa::find()
                ->where([
                    'id' => $itemSelecionadoId,
                    'despensa_id' => $despensa->id,
                ])
                ->one();

            if ($existente === null) {
                throw new NotFoundHttpException(
                    'Item não encontrado nesta despensa.'
                );
            }

            // Reutilizar os dados reais do item selecionado.
            $model->nome = $existente->nome;
            $model->unidade = $existente->unidade;
            $model->categoria_id = $existente->categoria_id;
            $model->validade = $existente->validade;
        }

        $decisao = $dados['decisaoDuplicado'] ?? null;

        if (!in_array(
            $decisao,
            [null, 'associar', 'separado'],
            true
        )) {
            throw new \yii\web\BadRequestHttpException(
                'Decisão de duplicado inválida.'
            );
        }

        if (!$model->validate()) {
            Yii::$app->response->setStatusCode(422);

            return [
                'erro' => 'Dados inválidos.',
                'detalhes' => $model->getErrors(),
            ];
        }

        $resultado = ItemDespensa::adicionarOuAcumular(
            $model,
            (int) Yii::$app->user->id,
            $itemSelecionadoId,
            $decisao
        );

        if ($resultado['estado'] === 'duplicado') {
            Yii::$app->response->setStatusCode(409);

            return [
                'estado' => 'duplicado',
                'mensagem' => 'Já existe um item semelhante.',
                'item' => $resultado['item'],
            ];
        }

        NotificadorMqtt::itensAlterados((int) $despensa->id);
        Yii::$app->response->setStatusCode(
            $resultado['estado'] === 'criado' ? 201 : 200
        );

        return [
            'estado' => $resultado['estado'],
            'item' => ItemDespensa::findOne($resultado['id']),
            'validadeDiferente' =>
                $resultado['validadeDiferente'] ?? false,
        ];
    }


    public function actionUpdate($id)
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        $dados = Yii::$app->request->getBodyParams();

        if (!is_array($dados)) {
            throw new \yii\web\BadRequestHttpException(
                'Dados JSON inválidos.'
            );
        }

        $transacao = Yii::$app->db->beginTransaction();

        try {
            // Bloquear o item para evitar alterações simultâneas.
            $encontrado = Yii::$app->db->createCommand(
                'SELECT id FROM {{%itens_despensa}}
                WHERE id = :id AND despensa_id = :despensa
                FOR UPDATE',
                [
                    ':id' => $id,
                    ':despensa' => $despensa->id,
                ]
            )->queryScalar();

            if ($encontrado === false) {
                throw new NotFoundHttpException(
                    'Item não encontrado nesta despensa.'
                );
            }

            $model = ItemDespensa::findOne((int) $id);
            $anterior = $model->quantidade;

            // Apenas estes campos podem ser alterados.
            $campos = [
                'nome',
                'quantidade',
                'unidade',
                'categoria_id',
                'validade',
            ];

            $alterou = false;

            foreach ($campos as $campo) {
                if (array_key_exists($campo, $dados)) {
                    $model->$campo = $dados[$campo];
                    $alterou = true;
                }
            }

            if (!$alterou) {
                $transacao->rollBack();
                throw new \yii\web\BadRequestHttpException(
                    'Não foram enviados campos para atualizar.'
                );
            }

            $model->despensa_id = $despensa->id;

            if (!$model->validate()) {
                $transacao->rollBack();
                Yii::$app->response->setStatusCode(422);

                return [
                    'erro' => 'Dados inválidos.',
                    'detalhes' => $model->getErrors(),
                ];
            }

            if (!$model->save(false)) {
                throw new \RuntimeException(
                    'Não foi possível atualizar o item.'
                );
            }

            if ((float) $anterior != (float) $model->quantidade) {
                \common\models\MovimentoStock::registar(
                    (int) $model->id,
                    (int) Yii::$app->user->id,
                    $anterior,
                    $model->quantidade
                );
            }

            $transacao->commit();

            NotificadorMqtt::itensAlterados((int) $despensa->id);

            return $model;

        } catch (\Throwable $e) {
            if ($transacao->getIsActive()) {
                $transacao->rollBack();
            }

            throw $e;
        }
    }

    public function actionDelete($id)
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        $transacao = Yii::$app->db->beginTransaction();

        try {
            $encontrado = Yii::$app->db->createCommand(
                'SELECT id FROM {{%itens_despensa}}
                WHERE id = :id AND despensa_id = :despensa
                FOR UPDATE',
                [
                    ':id' => $id,
                    ':despensa' => $despensa->id,
                ]
            )->queryScalar();

            if ($encontrado === false) {
                throw new NotFoundHttpException(
                    'Item não encontrado nesta despensa.'
                );
            }

            $model = ItemDespensa::findOne((int) $id);

            // Eliminar primeiro os movimentos do item.
            \common\models\MovimentoStock::deleteAll([
                'item_id' => $model->id,
            ]);

            if ($model->delete() !== 1) {
                throw new \RuntimeException(
                    'Não foi possível eliminar o item.'
                );
            }

            $transacao->commit();

            NotificadorMqtt::itensAlterados((int) $despensa->id);

            Yii::$app->response->setStatusCode(204);

            return null;

        } catch (\Throwable $e) {
            if ($transacao->getIsActive()) {
                $transacao->rollBack();
            }

            throw $e;
        }
    }
}