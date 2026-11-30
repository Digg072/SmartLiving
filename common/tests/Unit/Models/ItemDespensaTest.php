<?php

namespace common\tests\unit\models;

use Codeception\Test\Unit;
use common\models\ItemDespensa;
use common\models\MovimentoStock;
use common\models\Categoria;
use common\models\Despensa;
use common\models\User;

class ItemDespensaTest extends Unit
{
    public function testNomeObrigatorio(): void
    {
        // Criar um item sem nome.
        $item = new ItemDespensa();
        $item->nome = '';

        // Validar apenas o campo nome.
        $this->assertFalse($item->validate(['nome']));

        // Confirmar que existe um erro nesse campo.
        $this->assertTrue($item->hasErrors('nome'));
    }

    public function testQuantidadePredefinidaEUnidadeObrigatoria(): void
    {
        $item = new ItemDespensa();

        $item->quantidade = null;
        $item->unidade = '';

        // Validar os dois campos.
        $this->assertFalse(
            $item->validate(['quantidade', 'unidade'])
        );

        // A quantidade vazia assume automaticamente 0.
        $this->assertEquals(0.0, $item->quantidade);

        // A unidade continua a ser obrigatória.
        $this->assertTrue($item->hasErrors('unidade'));
    }

    public function testCriacaoEAcumulacaoDeStock(): void
    {
        // Criar utilizador de teste.
        $user = new User();
        $user->username = 'teste_stock_ut03';
        $user->email = 'teste_stock_ut03@example.test';
        $user->setPassword('Teste12345!');
        $user->generateAuthKey();
        $user->status = User::STATUS_ACTIVE;
        $user->created_at = time();
        $user->updated_at = time();

        $this->assertTrue($user->save(false));

        // Criar categoria.
        $categoria = new Categoria();
        $categoria->nome = 'Categoria Teste';

        $this->assertTrue($categoria->save(false));

        // Criar despensa individual.
        $despensa = new Despensa();
        $despensa->nome = 'Despensa Teste';
        $despensa->utilizador_id = $user->id;

        $this->assertTrue($despensa->save(false));

        // Criar produto com 5 unidades.
        $item = new ItemDespensa();
        $item->nome = 'Arroz';
        $item->quantidade = 5;
        $item->unidade = 'un';
        $item->categoria_id = $categoria->id;
        $item->despensa_id = $despensa->id;

        $resultado = ItemDespensa::adicionarOuAcumular(
            $item,
            (int) $user->id
        );

        $this->assertSame('criado', $resultado['estado']);

        // Adicionar mais 3 unidades ao mesmo produto.
        $novoItem = new ItemDespensa();
        $novoItem->nome = 'Arroz';
        $novoItem->quantidade = 3;
        $novoItem->unidade = 'un';
        $novoItem->categoria_id = $categoria->id;
        $novoItem->despensa_id = $despensa->id;

        $resultado2 = ItemDespensa::adicionarOuAcumular(
            $novoItem,
            (int) $user->id,
            (int) $resultado['id']
        );

        $this->assertSame('acumulado', $resultado2['estado']);

        // Confirmar que existe apenas um produto.
        $this->assertEquals(
            1,
            ItemDespensa::find()
                ->where(['despensa_id' => $despensa->id])
                ->count()
        );

        // Confirmar que a quantidade final é 8.
        $produto = ItemDespensa::findOne($resultado['id']);

        $this->assertEquals(8, $produto->quantidade);

        // Confirmar os dois movimentos de stock.
        $this->assertEquals(
            2,
            MovimentoStock::find()
                ->where(['item_id' => $produto->id])
                ->count()
        );
    }

    public function testQuantidadeConformeUnidade(): void
    {
        // Unidades não permitem valores decimais.
        $item = new ItemDespensa();
        $item->unidade = 'un';
        $item->quantidade = 1.5;

        $this->assertFalse($item->validate(['quantidade']));
        $this->assertTrue($item->hasErrors('quantidade'));

        // Unidades permitem números inteiros.
        $item = new ItemDespensa();
        $item->unidade = 'un';
        $item->quantidade = 2;

        $this->assertTrue($item->validate(['quantidade']));

        // Quilogramas não permitem duas casas decimais.
        $item = new ItemDespensa();
        $item->unidade = 'kg';
        $item->quantidade = 1.25;

        $this->assertFalse($item->validate(['quantidade']));
        $this->assertTrue($item->hasErrors('quantidade'));

        // Quilogramas permitem uma casa decimal.
        $item = new ItemDespensa();
        $item->unidade = 'kg';
        $item->quantidade = 1.2;

        $this->assertTrue($item->validate(['quantidade']));
    }
}