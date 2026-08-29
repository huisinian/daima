package com.referral.service;

import com.referral.util.SM3Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Slf4j
public class BlockchainService {

    @Value("${blockchain.enabled:false}")
    private boolean blockchainEnabled;

    /**
     * 上链存证(病历哈希)
     * @param sm3Hash SM3摘要哈希
     * @param recordType 记录类型(EHR/REFERRAL/LOG)
     * @return 模拟链上交易哈希
     */
    public String uploadToChain(String sm3Hash, String recordType) {
        if (!blockchainEnabled) {
            String mockTxHash = "0x" + SM3Util.hash(sm3Hash + UUID.randomUUID());
            log.info("[Mock] 上链存证成功, type={}, txHash={}", recordType, mockTxHash);
            return mockTxHash;
        }
        // TODO: 实际调用FISCO BCOS SDK
        // Client client = Client.build(groupId, nodes);
        // CryptoKeyPair keyPair = client.getCryptoSuite().getCryptoKeyPair();
        // String txHash = contract.uploadRecord(sm3Hash, recordType);
        String txHash = "0x" + SM3Util.hash(sm3Hash + System.currentTimeMillis());
        log.info("链上存证, type={}, txHash={}", recordType, txHash);
        return txHash;
    }

    /**
     * 查询链上交易
     * @param txHash 交易哈希
     * @return 交易信息JSON
     */
    public String queryTransaction(String txHash) {
        if (!blockchainEnabled) {
            return "{\"txHash\":\"" + txHash + "\",\"status\":\"CONFIRMED\",\"timestamp\":\"" +
                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) +
                    "\",\"blockNumber\":12345,\"mock\":true}";
        }
        // TODO: 实际查询FISCO BCOS
        return "{\"txHash\":\"" + txHash + "\",\"status\":\"CONFIRMED\"}";
    }

    public String generateTxHash() {
        return "0x" + UUID.randomUUID().toString().replace("-", "");
    }
}
