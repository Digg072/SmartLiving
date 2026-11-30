<?php

namespace frontend\tests\Functional;

use Yii;
use common\models\User;
use common\models\Categoria;
use common\models\Despensa;
use common\models\ItemDespensa;
use common\models\MovimentoStock;
use frontend\tests\Support\FunctionalTester;

class CriarItemCest
{
    public function testCriarItemPeloFormulario(
        FunctionalTester $I
    ): void {

        // Garantir que o teste não utiliza a base principal.
        if (
            !str_contains(
                Yii::$app->db->dsn,
                'dbname=smartliving_test'
            )
        ) {
            throw new \RuntimeException(
                'O teste deve utilizar smartliving_test.'
            );
        }

        // 1. Criar uma conta de teste.
        $user = new User();

        $user->username = 'teste_funcional_item';
        $user->email = 'teste_funcional_item@example.test';
        $user->setPassword('Teste12345!');
        $user->generateAuthKey();
        $user->status = User::STATUS_ACTIVE;
        $user->created_at = time();
        $user->updated_at = time();

        if (!$user->save(false)) {
            throw new \RuntimeException(
                'Não foi possível criar o utilizador de teste.'
            );
        }

        // 2. Atribuir a role de utilizador.
        $auth = Yii::$app->authManager;
        $role = $auth->getRole('utilizador');

        if ($role === null) {
            throw new \RuntimeException(
                'A role utilizador não existe na base de testes.'
            );
        }

        $auth->assign($role, $user->id);

        // 3. Criar uma categoria.
        $categoria = new Categoria();
        $categoria->nome = 'Categoria FT01';

        if (!$categoria->save(false)) {
            throw new \RuntimeException(
                'Não foi possível criar a categoria.'
            );
        }

        // 4. Criar uma despensa individual.
        $despensa = new Despensa();
        $despensa->nome = 'Despensa FT01';
        $despensa->utilizador_id = $user->id;

        if (!$despensa->save(false)) {
            throw new \RuntimeException(
                'Não foi possível criar a despensa.'
            );
        }

        // 5. Simular o utilizador autenticado.
        $I->amLoggedInAs($user);

        // 6. Abrir o formulário de criação.
        $I->amOnRoute('item/create');

        $I->seeResponseCodeIs(200);
        $I->see('Adicionar Item');

        // 7. Preencher e submeter no modo "Adicionar novo".
        $I->submitForm('#item-create-form', [
            'ItemDespensa' => [
                'categoria_id' => (string) $categoria->id,
                'nome' => 'Banana FT01',
                'unidade' => 'un',
                'quantidade' => '3',
                'validade' => '2026-12-10',
            ],
            'modoItem' => 'novo',
            'itemExistenteId' => '',
            'decisaoDuplicado' => '',
        ]);

        // 8. Confirmar que o item ficou guardado.
        $I->seeRecord(ItemDespensa::class, [
            'nome' => 'Banana FT01',
            'despensa_id' => $despensa->id,
            'categoria_id' => $categoria->id,
            'quantidade' => 3,
            'unidade' => 'un',
        ]);

        // 9. Confirmar o registo inicial do movimento.
        $item = ItemDespensa::findOne([
            'nome' => 'Banana FT01',
            'despensa_id' => $despensa->id,
        ]);

        if ($item === null) {
            throw new \RuntimeException(
                'O item não foi encontrado após a submissão.'
            );
        }

        $I->seeRecord(MovimentoStock::class, [
            'item_id' => $item->id,
            'quantidade_anterior' => 0,
            'quantidade_nova' => 3,
        ]);
    }
}
