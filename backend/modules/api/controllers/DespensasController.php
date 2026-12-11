<?php

namespace backend\modules\api\controllers;

use Yii;
use common\models\Despensa;
use common\models\ItemDespensa;
use common\models\User;
use common\models\Categoria;
use yii\filters\AccessControl;
use yii\filters\VerbFilter;
use yii\filters\auth\HttpBasicAuth;
use yii\rest\Controller;
use yii\web\ForbiddenHttpException;
use yii\web\NotFoundHttpException;

class DespensasController extends Controller
{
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

        // Autorização RBAC.
        $behaviors['access'] = [
            'class' => AccessControl::class,
            'rules' => [
                [
                    'allow' => true,
                    'actions' => ['ativa', 'itens'],
                    'roles' => ['consultarDespensa'],
                ],
            ],
        ];

        // Estas ações são apenas de consulta.
        $behaviors['verbs'] = [
            'class' => VerbFilter::class,
            'actions' => [
                'ativa' => ['GET'],
                'itens' => ['GET'],
            ],
        ];

        return $behaviors;
    }

    // MASTER: consultar a despensa ativa.
    public function actionAtiva()
    {
        $despensa = $this->obterDespensaAtiva();

        return $this->dadosDespensa($despensa);
    }

    // DETAIL: consultar os itens da despensa indicada.
    public function actionItens($id)
    {
        if (!Yii::$app->user->can('consultarItens')) {
            throw new ForbiddenHttpException(
                'Não tens permissão para consultar os itens.'
            );
        }

        $despensa = $this->obterDespensaAtiva();

        // Impedir acesso a despensas de outros utilizadores.
        if ((string) $id !== (string) $despensa->id) {
            throw new NotFoundHttpException(
                'Despensa não encontrada.'
            );
        }

        $itens = ItemDespensa::find()
            ->select([
                'id',
                'nome',
                'quantidade',
                'unidade',
                'categoria_id',
                'validade',
                'despensa_id',
            ])
            ->where(['despensa_id' => $despensa->id])
            ->orderBy(['nome' => SORT_ASC])
            ->asArray()
            ->all();


        $categorias = Categoria::find()
            ->select(['id', 'nome'])
            ->orderBy(['nome' => SORT_ASC])
            ->asArray()
            ->all();

        return [
            'despensa' => $this->dadosDespensa($despensa),
            'itens' => $itens,
            'categorias' => $categorias,
        ];

    }

    // Usar a lógica da despensa ativa já existente.
    private function obterDespensaAtiva(): Despensa
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        return $despensa;
    }

    // Preparar apenas os dados necessários ao Android.
    private function dadosDespensa(Despensa $despensa): array
    {
        return [
            'id' => (int) $despensa->id,
            'nome' => $despensa->nome,
            'tipo' => $despensa->agregado_id !== null
                ? 'familiar'
                : 'pessoal',
        ];
    }
}