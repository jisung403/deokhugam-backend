package com.deokhugam.backend.repository.query;

import com.deokhugam.backend.dto.cursor.CursorPageResponsePopularBookDto;
import com.deokhugam.backend.dto.cursor.CursorPageResponsePowerUserDto;
import com.deokhugam.backend.dto.dashboard.PopularBookQuery;
import com.deokhugam.backend.dto.dashboard.PowerUserQuery;

public interface PopularBookQueryRepository {
    CursorPageResponsePopularBookDto findByPopularBookIdWithCursor(PopularBookQuery query);
}
