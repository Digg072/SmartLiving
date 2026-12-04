<?php

namespace frontend\controllers;

use Yii;
use common\models\Categoria;
use common\models\Despensa;
use common\models\ItemDespensa;
use yii\filters\AccessControl;
use yii\helpers\ArrayHelper;
use yii\web\Controller;
use yii\web\NotFoundHttpException;
use yii\filters\VerbFilter;
use common\models\MovimentoStock;
use common\components\NotificadorMqtt;

class ItemController extends Controller
{

    public function behaviors(): array
    {
        return [
            'access' => [
                'class' => AccessControl::class,
                'rules' => [
                    [
                        'allow' => true,
                        'actions' => ['view'],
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
            ],
            'verbs' => [
                'class' => VerbFilter::class,
                'actions' => [
                    'delete' => ['POST'],
                ],
            ],
        ];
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

        $model = new ItemDespensa();
        $model->despensa_id = $despensa->id;

        $modoItem = 'existente';
        $itemSelecionadoId = 0;
        $duplicado = null;

        if ($model->load(Yii::$app->request->post())) {

            $modoItem = (string) Yii::$app->request->post(
                'modoItem',
                'existente'
            );

            $itemSelecionadoId = (int) Yii::$app->request->post(
                'itemExistenteId',
                0
            );

            $decisaoDuplicado = Yii::$app->request->post(
                'decisaoDuplicado'
            );

            if ($decisaoDuplicado === '') {
                $decisaoDuplicado = null;
            }

            // Ignorar alterações à despensa enviadas pelo formulário.
            $model->despensa_id = $despensa->id;

            if ($modoItem === 'existente') {

                // Validar o ID escolhido, a categoria e a despensa.
                $existente = ItemDespensa::find()
                    ->where([
                        'id' => $itemSelecionadoId,
                        'categoria_id' => $model->categoria_id,
                        'despensa_id' => $despensa->id,
                    ])
                    ->one();

                if ($existente === null) {
                    $model->addError(
                        'categoria_id',
                        'Seleciona um item existente desta categoria.'
                    );
                } else {
                    // Utilizar os dados reais da base de dados.
                    $model->nome = $existente->nome;
                    $model->unidade = $existente->unidade;
                    $model->validade = $existente->validade;
                }

                $decisaoDuplicado = null;

            } elseif ($modoItem === 'novo') {

                $itemSelecionadoId = 0;

                $model->nome = trim(
                    preg_replace(
                        '/[\s\p{Z}]+/u',
                        ' ',
                        (string) $model->nome
                    ) ?? (string) $model->nome
                );

                if (
                    !in_array(
                        $decisaoDuplicado,
                        [null, 'associar', 'separado'],
                        true
                    )
                ) {
                    $decisaoDuplicado = null;
                }

            } else {
                $model->addError(
                    'categoria_id',
                    'Seleciona um modo de criação válido.'
                );
            }

            if (!$model->hasErrors() && $model->validate()) {

                $resultado = ItemDespensa::adicionarOuAcumular(
                    $model,
                    (int) Yii::$app->user->id,
                    $modoItem === 'existente'
                        ? $itemSelecionadoId
                        : null,
                    $decisaoDuplicado
                );

                if ($resultado['estado'] === 'duplicado') {

                    // Mostrar a pergunta antes de qualquer gravação.
                    $duplicado = $resultado['item'];

                } else {

                    if ($resultado['estado'] === 'acumulado') {
                        $mensagem = 'Quantidade adicionada com sucesso.';

                        if ($resultado['validadeDiferente']) {
                            $mensagem .=
                                ' A validade original foi mantida.';
                        }
                    } else {
                        $mensagem = 'Item criado com sucesso.';
                    }

                    NotificadorMqtt::itensAlterados((int) $despensa->id);

                    Yii::$app->session->setFlash(
                        'success',
                        $mensagem
                    );

                    return $this->redirect(['/despensa/index']);
                }
            }
        }

        $categorias = \yii\helpers\ArrayHelper::map(
            Categoria::find()
                ->orderBy(['nome' => SORT_ASC])
                ->all(),
            'id',
            'nome'
        );

        // Apenas itens da despensa atualmente ativa.
        $itensExistentes = ItemDespensa::find()
            ->where(['despensa_id' => $despensa->id])
            ->orderBy(['nome' => SORT_ASC])
            ->all();

        return $this->render('create', [
            'model' => $model,
            'categorias' => $categorias,
            'itensExistentes' => $itensExistentes,
            'modoItem' => $modoItem,
            'itemSelecionadoId' => $itemSelecionadoId,
            'duplicado' => $duplicado,
        ]);
    }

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

        // Apenas consultar itens da despensa ativa
        $model = ItemDespensa::find()
            ->where([
                'id' => $id,
                'despensa_id' => $despensa->id,
            ])
            ->one();

        if ($model === null) {
            throw new NotFoundHttpException(
                'Item não encontrado nesta despensa.'
            );
        }

        $categoria = Categoria::findOne(
            $model->categoria_id
        );

        $movimentos = MovimentoStock::find()
            ->where(['item_id' => $model->id])
            ->orderBy([
                'data_movimento' => SORT_DESC,
                'id' => SORT_DESC,
            ])
            ->asArray()
            ->all();

        return $this->render('view', [
            'model' => $model,
            'nomeCategoria' => $categoria !== null
                ? $categoria->nome
                : 'Sem categoria',
            'movimentos' => $movimentos,
        ]);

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

        // Procurar o item apenas na despensa ativa
        $model = ItemDespensa::find()
            ->where([
                'id' => $id,
                'despensa_id' => $despensa->id,
            ])
            ->one();

        if ($model === null) {
            throw new NotFoundHttpException(
                'Item não encontrado nesta despensa.'
            );
        }

        // Guardar a quantidade anterior
        $quantidadeAnterior = $model->quantidade;

        if ($model->load(Yii::$app->request->post())) {

            // Impedir alteração da despensa por POST
            $model->despensa_id = $despensa->id;

            if ($model->validate()) {

                $transaction = Yii::$app->db->beginTransaction();

                try {
                    if (!$model->save(false)) {
                        throw new \RuntimeException(
                            'Não foi possível atualizar o item.'
                        );
                    }

                    // Registar apenas alterações de quantidade
                    if (
                        (float) $quantidadeAnterior
                        != (float) $model->quantidade
                    ) {
                        MovimentoStock::registar(
                            (int) $model->id,
                            (int) Yii::$app->user->id,
                            $quantidadeAnterior,
                            $model->quantidade
                        );
                    }

                    $transaction->commit();

                    NotificadorMqtt::itensAlterados((int) $despensa->id);

                    Yii::$app->session->setFlash(
                        'success',
                        'Item atualizado com sucesso.'
                    );

                    return $this->redirect([
                        'view',
                        'id' => $model->id,
                    ]);

                } catch (\Throwable $e) {
                    $transaction->rollBack();
                    throw $e;
                }
            }
        }

        $categorias = \yii\helpers\ArrayHelper::map(
            Categoria::find()
                ->orderBy(['nome' => SORT_ASC])
                ->all(),
            'id',
            'nome'
        );

        return $this->render('update', [
            'model' => $model,
            'categorias' => $categorias,
        ]);
    }


    public function actionDelete($id)
    {
        // Obter a despensa ativa do utilizador
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        // Procurar o item apenas na despensa ativa
        $model = ItemDespensa::find()
            ->where([
                'id' => $id,
                'despensa_id' => $despensa->id,
            ])
            ->one();

        if ($model === null) {
            throw new NotFoundHttpException(
                'Item não encontrado nesta despensa.'
            );
        }

        // Eliminar o item
        if ($model->delete() === false) {
            throw new \RuntimeException(
                'Não foi possível eliminar o item.'
            );
        }

        NotificadorMqtt::itensAlterados((int) $despensa->id);

        Yii::$app->session->setFlash(
            'success',
            'Item eliminado com sucesso.'
        );

        return $this->redirect(['/despensa/index']);
    }
}
