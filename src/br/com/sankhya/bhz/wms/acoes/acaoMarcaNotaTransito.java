package br.com.sankhya.bhz.wms.acoes;

import br.com.sankhya.bhz.utils.ErroUtils;
import br.com.sankhya.bhz.wms.acoes.model.geraMovTrans;
import br.com.sankhya.extensions.actionbutton.AcaoRotinaJava;
import br.com.sankhya.extensions.actionbutton.ContextoAcao;
import br.com.sankhya.extensions.actionbutton.Registro;
import br.com.sankhya.jape.vo.DynamicVO;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.jape.wrapper.JapeWrapper;
import br.com.sankhya.modelcore.util.DynamicEntityNames;

import java.math.BigDecimal;

public class acaoMarcaNotaTransito implements AcaoRotinaJava {
    JapeWrapper parSisDAO = JapeFactory.dao(DynamicEntityNames.PARAMETRO_SISTEMA);
    JapeWrapper cabDAO = JapeFactory.dao(DynamicEntityNames.CABECALHO_NOTA);
    JapeWrapper tpoDAO = JapeFactory.dao(DynamicEntityNames.TIPO_OPERACAO);
    JapeWrapper locDAO = JapeFactory.dao(DynamicEntityNames.LOCAL_ESTOQUE);


    @Override
    public void doAction(ContextoAcao contexto) throws Exception {
        Registro[] linhas = contexto.getLinhas();

        if (linhas.length > 1) {
            contexto.mostraErro("Selecione apenas 1 registro");
        }

        Registro linha = linhas[0];

        DynamicVO modEntTransVO = parSisDAO.findByPK("BHZMODESTTRANS", BigDecimal.ZERO);
        DynamicVO codLocTransVO = parSisDAO.findByPK("BHZCODLOCTRANS", BigDecimal.ZERO);

        BigDecimal nuNota = new BigDecimal(linha.getCampo("NUNOTA").toString());
        BigDecimal nuMod = null;
        BigDecimal codLocTrans = null;
        BigDecimal nuNotaMov = null;

        if (null == modEntTransVO || (null != modEntTransVO && modEntTransVO.asBigDecimalOrZero("INTEIRO").compareTo(BigDecimal.ZERO) <= 0)) {
            ErroUtils.disparaErro("Modelo de geração de estoque em trânsito não configurado. Favor revisar o parâmetro BHZ – Modelo Entrada Est. em Trânsito.");
        } else {
            nuMod = modEntTransVO.asBigDecimalOrZero("INTEIRO");
        }

        if (null == codLocTransVO || (null != codLocTransVO && codLocTransVO.asBigDecimalOrZero("INTEIRO").compareTo(BigDecimal.ZERO) <= 0)) {
            ErroUtils.disparaErro("Modelo de geração de estoque em trânsito não configurado. Favor revisar o parâmetro BHZ - Cód. Local Em Transito.");
        } else {
            codLocTrans = codLocTransVO.asBigDecimalOrZero("INTEIRO");
        }

        DynamicVO cabVO = cabDAO.findByPK(nuNota);
        DynamicVO tpoVO = tpoDAO.findByPK(cabVO.asBigDecimalOrZero("CODTIPOPER"), cabVO.asTimestamp("DHTIPOPER"));
        DynamicVO locVO = locDAO.findByPK(codLocTrans);


        if (null == tpoVO) {
            ErroUtils.disparaErro("Tipo de operação vinculado ao Modelo Entrada Est. em Trânsito não identificado, favor revisar parâmetro e modelo.");
        } else if (tpoVO.asString("ATIVO").equals("N")) {
            ErroUtils.disparaErro("Tipo de operação vinculado ao Modelo Entrada Est. em Trânsito não ativo, favor revisar parâmetro e modelo.");
        }

        if (null == locVO) {
            ErroUtils.disparaErro("Local vinculado ao parâmetro BHZ - Cód. Local Em Transito não localizado, favor revisar parâmetro e modelo.");
        } else if (locVO.asString("ATIVO").equals("N") || locVO.asString("ANALITICO").equals("N")) {
            ErroUtils.disparaErro("Local vinculado ao parâmetro BHZ - Cód. Local Em Transito não esta ativo ou não é analítico, favor revisar local.");
        }

        if (cabVO.asBigDecimalOrZero("AD_BHZNUNOTAESTTRANS").compareTo(BigDecimal.ZERO) == 0) {
            ErroUtils.disparaErro("Nota de compra já foi marcada como em trânsito. Favor revisar o lançamento.");
        }

        if (cabVO.asString("TIPMOV").equals("C") && !cabVO.asString("STATUSNOTA").equals("L") && !tpoVO.asString("UTILIZAWMS").equals("N")) {
            nuNotaMov = geraMovTrans.geraCabecalho(nuMod, codLocTrans, nuNota, "N", "N");
            linha.setCampo("AD_BHZNUNOTAESTTRANS", nuNotaMov);
            linha.setCampo("AD_BHZEMTRANSITO", "S");

        } else {
            ErroUtils.disparaErro("Não é permitido gerar movimento em trânsito. Favor revisar as condições: Nota de Compra, Não estar Confirmada e Nota Controlada por WMS).");
        }

        contexto.setMensagemRetorno("Nota Marcada em Transito!");
    }
}
