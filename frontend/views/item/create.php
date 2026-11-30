
<?php

use yii\bootstrap5\ActiveForm;
use yii\helpers\Html;
use yii\helpers\Json;
use yii\web\View;

/** @var View $this */
/** @var common\models\ItemDespensa $model */
/** @var array $categorias */
/** @var common\models\ItemDespensa[] $itensExistentes */
/** @var string $modoItem */
/** @var int $itemSelecionadoId */
/** @var common\models\ItemDespensa|null $duplicado */

$this->title = 'Adicionar Item';

$dadosItens = array_map(
        static fn($item) => [
                'id' => (int) $item->id,
                'categoria_id' => (int) $item->categoria_id,
                'nome' => $item->nome,
                'unidade' => $item->unidade,
                'validade' => $item->validade,
        ],
        $itensExistentes
);
?>

<div class="container py-4">

    <?= Html::a(
            '← Voltar para a despensa',
            ['/despensa/index'],
            ['class' => 'btn btn-outline-secondary mb-4']
    ) ?>

    <div class="card border-0 shadow-sm rounded-4 mx-auto"
         style="max-width: 800px;">

        <div class="card-body p-4 p-md-5">

            <h1 class="h3 fw-bold mb-2">
                <?= Html::encode($this->title) ?>
            </h1>

            <p class="text-muted mb-4">
                Seleciona uma categoria e escolhe um item
                existente ou cria um novo.
            </p>

            <?php $form = ActiveForm::begin([
                    'id' => 'item-create-form',
            ]); ?>

            <?= Html::hiddenInput(
                    'modoItem',
                    $modoItem,
                    ['id' => 'modo-item']
            ) ?>

            <?= Html::hiddenInput(
                    'decisaoDuplicado',
                    '',
                    ['id' => 'decisao-duplicado']
            ) ?>

            <?= $form->field($model, 'categoria_id')
                    ->dropDownList($categorias, [
                            'prompt' => 'Seleciona uma categoria',
                            'id' => 'item-categoria',
                    ])
                    ->label('Categoria') ?>

            <div class="row g-2 align-items-end mb-3">

                <div class="col-md-8">
                    <?= Html::label(
                            'Item existente',
                            'item-existente-id',
                            ['class' => 'form-label fw-semibold']
                    ) ?>

                    <?= Html::dropDownList(
                            'itemExistenteId',
                            $itemSelecionadoId,
                            [],
                            [
                                    'id' => 'item-existente-id',
                                    'class' => 'form-select',
                            ]
                    ) ?>
                </div>

                <div class="col-md-4">
                    <?= Html::button(
                            'Adicionar novo',
                            [
                                    'id' => 'alternar-modo',
                                    'class' => 'btn btn-outline-warning w-100',
                                    'type' => 'button',
                            ]
                    ) ?>
                </div>
            </div>

            <?= $form->field($model, 'nome')
                    ->textInput([
                            'id' => 'item-nome',
                            'maxlength' => true,
                            'readonly' => true,
                    ])
                    ->label('Nome do Item') ?>

            <?= $form->field($model, 'unidade')
                    ->dropDownList([
                            'un' => 'Unidades (un)',
                            'kg' => 'Quilogramas (kg)',
                            'g' => 'Gramas (g)',
                            'L' => 'Litros (L)',
                            'ml' => 'Mililitros (ml)',
                    ], [
                            'prompt' => 'Seleciona uma unidade',
                            'id' => 'item-unidade',
                    ])
                    ->label('Unidade') ?>

            <?= $form->field($model, 'quantidade')
                    ->input('number', [
                            'id' => 'item-quantidade',
                            'min' => 0,
                            'step' => '0.1',
                    ]) ?>

            <?= $form->field($model, 'validade')
                    ->input('date', [
                            'id' => 'item-validade',
                    ])
                    ->label('Data de Validade') ?>

            <?php if ($duplicado !== null): ?>

                <div class="alert alert-warning mt-4">

                    <h2 class="h6 fw-bold">
                        Já existe um item com este nome!
                    </h2>

                    <p>
                        Encontrámos
                        <strong><?= Html::encode($duplicado->nome) ?></strong>
                        na categoria
                        <strong><?= Html::encode(
                                    $categorias[(int) $duplicado->categoria_id]
                                    ?? 'Sem categoria'
                            ) ?></strong>.
                    </p>

                    <p>
                        Queres associar a quantidade ao item existente?
                        Se associares, serão mantidas a categoria,
                        a unidade e a validade desse item.
                    </p>

                    <div class="d-flex flex-wrap gap-2">

                        <?= Html::submitButton(
                                'Sim, associar',
                                [
                                        'id' => 'confirmar-associacao',
                                        'class' => 'btn btn-warning',
                                        'onclick' =>
                                                "document.getElementById('decisao-duplicado').value='associar';",
                                ]
                        ) ?>

                        <?= Html::submitButton(
                                'Não, criar separado',
                                [
                                        'id' => 'criar-separado',
                                        'class' => 'btn btn-outline-dark',
                                        'onclick' =>
                                                "document.getElementById('decisao-duplicado').value='separado';",
                                ]
                        ) ?>

                    </div>
                </div>

            <?php else: ?>

                <div class="d-flex flex-wrap gap-2 mt-4">

                    <?= Html::a(
                            'Cancelar',
                            ['/despensa/index'],
                            ['class' => 'btn btn-outline-secondary']
                    ) ?>

                    <?= Html::submitButton(
                            'Guardar Item',
                            [
                                    'id' => 'guardar-item',
                                    'class' => 'btn text-white',
                                    'style' => 'background-color: #f87f02;',
                            ]
                    ) ?>

                </div>

            <?php endif; ?>

            <?php ActiveForm::end(); ?>

        </div>
    </div>
</div>

<?php

$js = <<<'JS'
(function () {
    const itens = __ITENS__;
    const itemInicial = __ITEM_INICIAL__;

    const $categoria = $('#item-categoria');
    const $lista = $('#item-existente-id');
    const $modo = $('#modo-item');
    const $botao = $('#alternar-modo');

    const $nome = $('#item-nome');
    const $quantidade = $('#item-quantidade');
    const $unidade = $('#item-unidade');
    const $validade = $('#item-validade');

    const $guardar = $('#guardar-item');

    function limparItem() {
        $nome.val('');
        $unidade.val('');
        $validade.val('');
    }

    function carregarLista() {
        const categoriaId = Number($categoria.val());

        $lista.empty();
        $lista.append(new Option('Seleciona um item', ''));

        const disponiveis = itens.filter(
            item => item.categoria_id === categoriaId
        );

        disponiveis.forEach(function (item) {
            $lista.append(new Option(item.nome, item.id));
        });

        if (
            disponiveis.some(item => item.id === itemInicial) &&
            $modo.val() === 'existente'
        ) {
            $lista.val(String(itemInicial));
        } else {
            $lista.val('');
        }

        if (disponiveis.length === 0 && categoriaId) {
            $lista.append(new Option(
                'Não existem itens nesta categoria',
                ''
            ));
        }
    }

    function preencherItemExistente() {
        const itemId = Number($lista.val());
        const categoriaId = Number($categoria.val());

        const item = itens.find(
            x => x.id === itemId &&
                 x.categoria_id === categoriaId
        );

        if (item) {
            $nome.val(item.nome);
            $unidade.val(item.unidade).trigger('change');
            $validade.val(item.validade || '');
        } else {
            limparItem();
        }
    }

    function atualizarCampos() {
        const temCategoria = Boolean($categoria.val());
        const novo = $modo.val() === 'novo';

        $botao.prop('disabled', !temCategoria);

        $botao.text(
            novo ? 'Selecionar existente' : 'Adicionar novo'
        );

        $lista.prop('disabled', !temCategoria || novo);

        $nome.prop('disabled', !temCategoria);
        $nome.prop('readOnly', !novo);

        $unidade.prop('disabled', !temCategoria || !novo);

        $quantidade.prop('disabled', !temCategoria);

        // A validade do item existente é mantida.
        $validade.prop('disabled', !temCategoria || !novo);

        $guardar.prop('disabled', !temCategoria);
        
        $quantidade.attr('step', $unidade.val() === 'un' ? '1' : '0.1');
    }
    
    $unidade.on('change', atualizarCampos);

    $categoria.on('change', function () {
        $modo.val('existente');
        $quantidade.val('');
        limparItem();
        carregarLista();
        atualizarCampos();
    });

    $lista.on('change', function () {
        preencherItemExistente();
    });

    $botao.on('click', function () {
        if (!$categoria.val()) {
            return;
        }

        const novo = $modo.val() !== 'novo';

        $modo.val(novo ? 'novo' : 'existente');

        $lista.val('');
        limparItem();
        atualizarCampos();

        if (novo) {
            $nome.trigger('focus');
        }
    });

    carregarLista();

    if ($modo.val() === 'existente') {
        preencherItemExistente();
    }

    atualizarCampos();
})();
JS;

$this->registerJs(
        str_replace(
                ['__ITENS__', '__ITEM_INICIAL__'],
                [
                        Json::htmlEncode($dadosItens),
                        (string) (int) $itemSelecionadoId,
                ],
                $js
        ),
        View::POS_READY
);
?>