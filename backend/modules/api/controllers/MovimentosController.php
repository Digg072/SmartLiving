<?php

namespace backend\modules\api\controllers;

use Yii;
use common\models\Despensa;
use common\models\MovimentoStock;
use common\models\ItemDespensa;
use common\models\User;
use common\models\UserProfile;
use yii\filters\AccessControl;
use yii\filters\VerbFilter;
use yii\filters\auth\HttpBasicAuth;
use yii\rest\Controller;
use yii\web\NotFoundHttpException;
use yii\web\BadRequestHttpException;

class MovimentosController extends Controller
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
                    'actions' => ['recentes'],
                    'roles' => ['consultarHistoricoStock'],
                ],
            ],
        ];

        $behaviors['verbs'] = [
            'class' => VerbFilter::class,
            'actions' => [
                'recentes' => ['GET'],
            ],
        ];

        return $behaviors;
    }

    public function actionRecentes($limite = 5)
    {
        $despensa = Despensa::obterAtivaPara(
            (int) Yii::$app->user->id
        );

        if ($despensa === null) {
            throw new NotFoundHttpException(
                'Despensa ativa não encontrada.'
            );
        }

        $limite = filter_var(
            $limite,
            FILTER_VALIDATE_INT
        );

        if (
            $limite === false ||
            $limite < 1 ||
            $limite > 50
        ) {
            throw new BadRequestHttpException(
                'Limite de movimentos inválido.'
            );
        }

        return MovimentoStock::find()
            ->alias('m')
            ->select([
                'm.id',
                'm.item_id',
                'item_nome' => 'i.nome',
                'm.utilizador_id',
                'utilizador_nome' =>
                    new \yii\db\Expression(
                        'COALESCE(p.nome, u.username)'
                    ),
                'm.quantidade_anterior',
                'm.quantidade_nova',
                'm.data_movimento',
            ])
            ->innerJoin(
                ['i' => ItemDespensa::tableName()],
                'i.id = m.item_id'
            )
            ->innerJoin(
                ['u' => User::tableName()],
                'u.id = m.utilizador_id'
            )
            ->leftJoin(
                ['p' => UserProfile::tableName()],
                'p.user_id = u.id'
            )
            ->where([
                'i.despensa_id' => $despensa->id,
            ])
            ->orderBy([
                'm.data_movimento' => SORT_DESC,
                'm.id' => SORT_DESC,
            ])
            ->limit($limite)
            ->asArray()
            ->all();
    }
}