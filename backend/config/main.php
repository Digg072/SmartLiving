<?php

$params = array_merge(
    require __DIR__ . '/../../common/config/params.php',
    require __DIR__ . '/../../common/config/params-local.php',
    require __DIR__ . '/params.php',
    require __DIR__ . '/params-local.php'
);

return [
    'id' => 'app-backend',
    'basePath' => dirname(__DIR__),
    'controllerNamespace' => 'backend\controllers',
    'bootstrap' => ['log'],
    'modules' => [
        'api' => [
            'class' => \backend\modules\api\ModuleAPI::class,
        ],
    ],
    'as access' => [
        'class' => \yii\filters\AccessControl::class,
        'rules' => [
            // Login e página de erro acessíveis a todos
            [
                'allow' => true,
                'controllers' => ['site'],
                'actions' => ['login', 'error'],
            ],

            // Qualquer utilizador autenticado pode terminar sessão
            [
                'allow' => true,
                'controllers' => ['site'],
                'actions' => ['logout'],
                'roles' => ['@'],
            ],

            [
                'allow' => true,
                'matchCallback' => static function ($rule, $action): bool {
                    return in_array(
                        $action->controller->uniqueId,
                        ['api/itens', 'api/agregados','api/utilizadores', 'api/despensas','api/movimentos',],
                        true
                    );
                },
            ],

            // Apenas administradores podem aceder ao Back-Office
            [
                'allow' => true,
                'roles' => ['administrador'],
            ],
        ],
    ],
    'components' => [
        'request' => [
            'csrfParam' => '_csrf-backend',
            'parsers' => [
                'application/json' => \yii\web\JsonParser::class,
            ],
        ],
        'user' => [
            'identityClass' => \common\models\User::class,
            'enableAutoLogin' => true,
            'identityCookie' => ['name' => '_identity-backend', 'httpOnly' => true],
        ],
        'session' => [
            // this is the name of the session cookie used for login on the backend
            'name' => 'advanced-backend',
        ],
        'log' => [
            'traceLevel' => YII_DEBUG ? 3 : 0,
            'targets' => [
                [
                    'class' => \yii\log\FileTarget::class,
                    'levels' => ['error', 'warning'],
                ],
            ],
        ],
        'errorHandler' => [
            'errorAction' => 'site/error',
        ],
        'urlManager' => [
            'enablePrettyUrl' => true,
            'showScriptName' => false,
            'enableStrictParsing' => false,
            'rules' => [
                [
                    'class' => \yii\rest\UrlRule::class,
                    'controller' => [
                        'api/itens',
                        'api/utilizadores',
                    ],
                    'pluralize' => false,
                ],
                [
                    'class' => \yii\rest\UrlRule::class,
                    'controller' => 'api/agregados',
                    'pluralize' => false,

                    'tokens' => [
                        '{id}' => '<id:\d+>',
                        '{userId}' => '<userId:\d+>',
                    ],

                    'extraPatterns' => [
                        'GET {id}/membros' => 'membros',
                        'POST {id}/membros' => 'adicionar-membro',
                        'DELETE {id}/membros/{userId}' => 'remover-membro',
                        'POST {id}/sair' => 'sair',
                    ],
                ],
                [
                    'class' => \yii\rest\UrlRule::class,
                    'controller' => 'api/despensas',
                    'pluralize' => false,
                    'patterns' => [],
                    'extraPatterns' => [
                        'GET ativa' => 'ativa',
                        'GET {id}/itens' => 'itens',
                    ],
                ],
                [
                    'class' => \yii\rest\UrlRule::class,
                    'controller' => 'api/movimentos',
                    'pluralize' => false,
                    'patterns' => [],
                    'extraPatterns' => [
                        'GET recentes' => 'recentes',
                    ],
                ],
            ],
        ],
        'assetManager' => [
            'bundles' => [
                \yii\bootstrap5\BootstrapAsset::class => [
                    'css' => [],
                ],
            ],
        ],
    ],
    'params' => $params,
];
