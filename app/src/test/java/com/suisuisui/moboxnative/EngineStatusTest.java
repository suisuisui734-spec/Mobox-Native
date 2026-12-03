package com.suisuisui.moboxnative;

import org.junit.Test;
import static org.junit.Assert.*;

public class EngineStatusTest {
    @Test public void reportRequiresAllEnginePartsAndLauncher() {
        EngineStatus.Report report=new EngineStatus.Report(true,true,true,true,false,"launcher missing");
        assertFalse(report.ready());
        EngineStatus.Report complete=new EngineStatus.Report(true,true,true,true,true,"ready");
        assertTrue(complete.ready());
    }
    @Test public void diagnosticsBridgeAloneNeverMeansEngineReady() {
        EngineStatus.Report report=new EngineStatus.Report(true,false,false,false,false,"scaffold only");
        assertFalse(report.ready());
    }
}
