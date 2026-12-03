<?php

namespace backend\modules\api;

/**
 * api module definition class
 */
class ModuleAPI extends \yii\base\Module
{
    public $controllerNamespace = 'backend\modules\api\controllers';

    public function init()
    {
        parent::init();

        // A API REST não utiliza sessões Web.
        \Yii::$app->user->enableSession = false;
    }
}
