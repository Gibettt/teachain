// src/services/roleWallets.js
import { ethers } from "ethers";
import {
    RPC_URL,
    PLUCKING_ADDRESS,
    PLUCKING_PK,
    WITHERING_ADDRESS,
    WITHERING_PK,
    ROLLING_ADDRESS,
    ROLLING_PK,
    WRAPPING_HEAPING_ADDRESS,
    WRAPPING_HEAPING_PK,
    PARTIAL_OXIDATION_ADDRESS,
    PARTIAL_OXIDATION_PK,
    OXIDATION_ADDRESS,
    OXIDATION_PK,
    FERMENTATION_ADDRESS,
    FERMENTATION_PK,
    DRYING_ADDRESS,
    DRYING_PK,
    ROASTING_ADDRESS,
    ROASTING_PK,
    AGING_ADDRESS,
    AGING_PK,
    PRESSING_ADDRESS,
    PRESSING_PK,
    PACKING_ADDRESS,
    PACKING_PK,
} from "../config/env.js";

const provider = new ethers.JsonRpcProvider(RPC_URL);

// Map address → private key
const ROLE_WALLETS = new Map([
    [PLUCKING_ADDRESS?.toLowerCase(), PLUCKING_PK],
    [WITHERING_ADDRESS?.toLowerCase(), WITHERING_PK],
    [ROLLING_ADDRESS?.toLowerCase(), ROLLING_PK],
    [WRAPPING_HEAPING_ADDRESS?.toLowerCase(), WRAPPING_HEAPING_PK],
    [PARTIAL_OXIDATION_ADDRESS?.toLowerCase(), PARTIAL_OXIDATION_PK],
    [OXIDATION_ADDRESS?.toLowerCase(), OXIDATION_PK],
    [FERMENTATION_ADDRESS?.toLowerCase(), FERMENTATION_PK],
    [DRYING_ADDRESS?.toLowerCase(), DRYING_PK],
    [ROASTING_ADDRESS?.toLowerCase(), ROASTING_PK],
    [AGING_ADDRESS?.toLowerCase(), AGING_PK],
    [PRESSING_ADDRESS?.toLowerCase(), PRESSING_PK],
    [PACKING_ADDRESS?.toLowerCase(), PACKING_PK],
]);


export function getWalletForAddress(address) {
    const pk = ROLE_WALLETS.get(address.toLowerCase());
    if (!pk) {
        throw new Error("Private key tidak ditemukan");
    }
    return new ethers.Wallet(pk, provider);
}