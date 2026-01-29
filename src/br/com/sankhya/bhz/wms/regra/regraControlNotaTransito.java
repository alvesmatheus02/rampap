package br.com.sankhya.bhz.wms.regra;

import br.com.sankhya.jape.core.JapeSession;
import br.com.sankhya.jape.vo.DynamicVO;
import br.com.sankhya.jape.wrapper.JapeFactory;
import br.com.sankhya.jape.wrapper.JapeWrapper;
import br.com.sankhya.modelcore.comercial.ContextoRegra;
import br.com.sankhya.modelcore.comercial.IFBlock;
import br.com.sankhya.modelcore.comercial.Regra;
import br.com.sankhya.modelcore.util.DynamicEntityNames;

import java.math.BigDecimal;

public class regraControlNotaTransito implements Regra {
    JapeWrapper cabDAO = JapeFactory.dao(DynamicEntityNames.CABECALHO_NOTA);

    @Override
    public void beforeInsert(ContextoRegra ctx) throws Exception {

    }

    @Override
    public void beforeUpdate(ContextoRegra ctx) throws Exception {

    }

    @Override
    public void beforeDelete(ContextoRegra ctx) throws Exception {

    }

    @Override
    public void afterInsert(ContextoRegra ctx) throws Exception {

    }

    @Override
    public void afterUpdate(ContextoRegra ctx) throws Exception {
        DynamicVO vo = ctx.getPrePersistEntityState().getNewVO();

        boolean tgfCab = "CabecalhoNota".equals(ctx.getPrePersistEntityState().getDao().getEntityName());

        if(tgfCab) {
            boolean confirmando = JapeSession.getPropertyAsBoolean("CabecalhoNota.confirmando.nota", Boolean.FALSE);

            if(confirmando) {
                if (vo.asBigDecimalOrZero("AD_BHZNUNOTAESTTRANS").compareTo(BigDecimal.ZERO) > 0) {
                    cabDAO.deleteByCriteria("NUNOTA = ?", vo.asBigDecimalOrZero("AD_BHZNUNOTAESTTRANS"));

                    cabDAO.prepareToUpdateByPK(vo.asBigDecimalOrZero("NUNOTA"))
                            .set("AD_BHZEMTRANSITO","N")
                            .update();
                }
            }
        }
    }

    @Override
    public void afterDelete(ContextoRegra ctx) throws Exception {
        DynamicVO vo = ctx.getPrePersistEntityState().getNewVO();

        boolean tgfCab = "CabecalhoNota".equals(ctx.getPrePersistEntityState().getDao().getEntityName());

        if(tgfCab) {
            if (vo.asBigDecimalOrZero("AD_BHZNUNOTAESTTRANS").compareTo(BigDecimal.ZERO) > 0) {
                cabDAO.deleteByCriteria("NUNOTA = ?", vo.asBigDecimalOrZero("AD_BHZNUNOTAESTTRANS"));
            }
        }
    }
}
