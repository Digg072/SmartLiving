<?php

namespace common\components;

use Yii;
use common\mosquitto\phpMQTT;

class NotificadorMqtt
{
    public static function itensAlterados(int $despensaId): void
    {
        try {
            $servidor = '127.0.0.1';
            $porta = 1883;

            $clienteId = 'smartliving-php-' .
                bin2hex(random_bytes(6));

            $mqtt = new phpMQTT(
                $servidor,
                $porta,
                $clienteId
            );

            if (!$mqtt->connect(true, null)) {
                Yii::warning(
                    'Não foi possível ligar ao Mosquitto.',
                    __METHOD__
                );

                return;
            }

            // Cada despensa tem o seu próprio tópico.
            $topico = 'smartliving/despensas/' .
                $despensaId . '/itens';

            // A mensagem apenas avisa que existem alterações.
            // Os dados reais são consultados pela API REST.
            $mensagem = json_encode(
                ['evento' => 'atualizacao'],
                JSON_THROW_ON_ERROR
            );

            $mqtt->publish(
                $topico,
                $mensagem,
                0,
                false
            );

            $mqtt->close();

        } catch (\Throwable $e) {
            Yii::warning(
                'Erro MQTT: ' . $e->getMessage(),
                __METHOD__
            );
        }
    }
}