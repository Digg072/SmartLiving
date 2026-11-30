<?php

namespace common\models;

use Yii;


/**
 * This is the model class for table "itens_despensa".
 *
 * @property int $id
 * @property string $nome
 * @property float $quantidade
 * @property string $unidade
 * @property string|null $validade
 * @property int $despensa_id
 * @property int $categoria_id
 */
class ItemDespensa extends \yii\db\ActiveRecord
{


    /**
     * {@inheritdoc}
     */
    public static function tableName()
    {
        return 'itens_despensa';
    }

    /**
     * {@inheritdoc}
     */
    public function rules(): array
    {
        return [
            [['validade'], 'default', 'value' => null],
            [['quantidade'], 'default', 'value' => 0.00],
            [['nome', 'unidade', 'despensa_id', 'categoria_id'], 'required'],
            [['quantidade'], 'required'],
            [['quantidade'], 'number', 'min' => 0],
            [['quantidade'], 'validarQuantidadeUnidade'],
            ['quantidade', 'validarPassoQuantidade'],
            [['validade'], 'default', 'value' => null],
            [['validade'], 'date', 'format' => 'php:Y-m-d'],
            [['despensa_id', 'categoria_id'], 'integer'],
            [['nome'], 'string', 'max' => 150],
            [['unidade'], 'string', 'max' => 30],
            [['unidade'], 'in', 'range' => [
                'un', 'kg', 'g', 'L', 'ml', 'pacote', 'lata'
            ]],
            [['categoria_id'], 'exist', 'skipOnError' => true, 'targetClass' => Categoria::class, 'targetAttribute' => ['categoria_id' => 'id']],
            [['despensa_id'], 'exist', 'skipOnError' => true, 'targetClass' => Despensa::class, 'targetAttribute' => ['despensa_id' => 'id']],
            ['nome', 'validarNomeDuplicadoNaEdicao'],
        ];
    }


    public function validarQuantidadeUnidade($attribute, $params): void
    {
        $unidadesInteiras = ['un', 'pacote', 'lata'];

        if (
            in_array($this->unidade, $unidadesInteiras, true)
            && is_numeric($this->$attribute)
        ) {
            $quantidade = (float) $this->$attribute;

            if (abs($quantidade - round($quantidade)) > 0.000001) {
                $this->addError(
                    $attribute,
                    'Esta unidade apenas permite quantidades inteiras.'
                );
            }
        }
    }

    public function validarPassoQuantidade($attribute, $params)
    {
        if (
            $this->hasErrors($attribute) ||
            !is_numeric($this->$attribute)
        ) {
            return;
        }

        $quantidade = (float) $this->$attribute;

        if ($this->unidade === 'un') {
            // Unidades: apenas números inteiros.
            if (abs($quantidade - round($quantidade)) > 0.000001) {
                $this->addError(
                    $attribute,
                    'Para unidades, a quantidade deve ser um número inteiro.'
                );
            }
        } else {
            // Restantes unidades: no máximo uma casa decimal.
            if (abs($quantidade * 10 - round($quantidade * 10)) > 0.000001) {
                $this->addError(
                    $attribute,
                    'A quantidade só pode ter uma casa decimal.'
                );
            }
        }
    }

    /**
     * {@inheritdoc}
     */
    public function attributeLabels()
    {
        return [
            'id' => 'ID',
            'nome' => 'Nome',
            'quantidade' => 'Quantidade',
            'unidade' => 'Unidade',
            'validade' => 'Validade',
            'despensa_id' => 'Despensa ID',
            'categoria_id' => 'Categoria',
        ];
    }


    public static function normalizarNome(string $nome): string
    {
        // Ignorar acentos comuns em português
        $nome = strtr($nome, [
            'á' => 'a', 'à' => 'a', 'â' => 'a', 'ã' => 'a',
            'Á' => 'a', 'À' => 'a', 'Â' => 'a', 'Ã' => 'a',
            'é' => 'e', 'ê' => 'e', 'É' => 'e', 'Ê' => 'e',
            'í' => 'i', 'Í' => 'i',
            'ó' => 'o', 'ô' => 'o', 'õ' => 'o',
            'Ó' => 'o', 'Ô' => 'o', 'Õ' => 'o',
            'ú' => 'u', 'Ú' => 'u',
            'ç' => 'c', 'Ç' => 'c',
        ]);

        // Ignorar espaços e maiúsculas
        $nome = preg_replace('/[\s\p{Z}]+/u', '', $nome) ?? $nome;

        $nome = strtolower($nome);

        return preg_replace('/^(.{2,}[aeiou])s$/u', '$1', $nome) ?? $nome;
    }

    public static function adicionarOuAcumular(
        self $novo,
        int $utilizadorId,
        ?int $itemSelecionadoId = null,
        ?string $decisaoDuplicado = null
    ): array {
        $db = static::getDb();
        $transacao = $db->beginTransaction();

        try {
            // Manter o bloqueio para evitar alterações simultâneas.
            $despensaId = $db->createCommand(
                'SELECT id FROM {{%despensas}}
             WHERE id = :id FOR UPDATE',
                [':id' => $novo->despensa_id]
            )->queryScalar();

            if ($despensaId === false) {
                throw new \RuntimeException('Despensa não encontrada.');
            }

            $existente = null;

            if ($itemSelecionadoId !== null) {

                // Modo: selecionar um item existente.
                $existente = self::find()
                    ->where([
                        'id' => $itemSelecionadoId,
                        'despensa_id' => $novo->despensa_id,
                        'categoria_id' => $novo->categoria_id,
                    ])
                    ->one();

                if ($existente === null) {
                    throw new \RuntimeException(
                        'O item selecionado não pertence à categoria e despensa indicadas.'
                    );
                }

            } else {

                // Modo: escrever um novo nome.
                // A deteção mantém a normalização que já utilizávamos.
                $itens = self::find()
                    ->where(['despensa_id' => $novo->despensa_id])
                    ->orderBy(['id' => SORT_ASC])
                    ->all();

                foreach ($itens as $item) {
                    if (
                        self::normalizarNome($item->nome) ===
                        self::normalizarNome($novo->nome)
                    ) {
                        if ($existente === null) {
                            $existente = $item;
                        }

                        // Preferir o item que corresponde à
                        // categoria e unidade introduzidas.
                        if (
                            (int) $item->categoria_id ===
                            (int) $novo->categoria_id &&
                            $item->unidade === $novo->unidade
                        ) {
                            $existente = $item;
                            break;
                        }
                    }
                }

                // Encontrou um duplicado, mas ainda não existe decisão.
                if (
                    $existente !== null &&
                    $decisaoDuplicado === null
                ) {
                    $transacao->rollBack();

                    return [
                        'estado' => 'duplicado',
                        'item' => $existente,
                    ];
                }

                // O utilizador recusou a associação.
                if ($decisaoDuplicado === 'separado') {
                    $existente = null;
                }
            }

            if ($existente !== null) {

                // Associar ao item existente.
                // Categoria, unidade e nome do existente prevalecem.
                $novo->nome = $existente->nome;
                $novo->categoria_id = $existente->categoria_id;
                $novo->unidade = $existente->unidade;

                $anterior = number_format(
                    (float) $existente->quantidade,
                    2,
                    '.',
                    ''
                );

                $nova = number_format(
                    (float) $anterior + (float) $novo->quantidade,
                    2,
                    '.',
                    ''
                );

                $validadeDiferente =
                    (string) $novo->validade !==
                    (string) $existente->validade;

                if ($nova !== $anterior) {
                    if (
                        $existente->updateAttributes([
                            'quantidade' => $nova,
                        ]) !== 1
                    ) {
                        throw new \RuntimeException(
                            'Não foi possível atualizar a quantidade.'
                        );
                    }

                    MovimentoStock::registar(
                        (int) $existente->id,
                        $utilizadorId,
                        $anterior,
                        $nova
                    );
                }

                $transacao->commit();

                return [
                    'estado' => 'acumulado',
                    'id' => $existente->id,
                    'validadeDiferente' => $validadeDiferente,
                ];
            }

            // Criar um novo item independente.
            if (!$novo->save(false)) {
                throw new \RuntimeException(
                    'Não foi possível criar o item.'
                );
            }

            MovimentoStock::registar(
                (int) $novo->id,
                $utilizadorId,
                '0.00',
                $novo->quantidade
            );

            $transacao->commit();

            return [
                'estado' => 'criado',
                'id' => $novo->id,
            ];

        } catch (\Throwable $e) {
            if ($transacao->getIsActive()) {
                $transacao->rollBack();
            }

            throw $e;
        }
    }

    public function validarNomeDuplicadoNaEdicao($attribute, $params): void
    {
        if ($this->isNewRecord) {
            return;
        }

        $novoNome = self::normalizarNome($this->$attribute);
        $nomeAnterior = self::normalizarNome($this->getOldAttribute('nome'));

        if ($novoNome === $nomeAnterior) {
            return;
        }

        $nomesNaDespensa = self::find()
            ->select('nome')
            ->where(['despensa_id' => $this->getOldAttribute('despensa_id')])
            ->andWhere(['<>', 'id', $this->getOldPrimaryKey()])
            ->column();

        foreach ($nomesNaDespensa as $nome) {
            if (self::normalizarNome($nome) === $novoNome) {
                $this->addError(
                    $attribute,
                    'Já existe outro item com este nome na tua despensa.'
                );
                return;
            }
        }
    }
}
